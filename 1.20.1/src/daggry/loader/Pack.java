package daggry.loader;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.world.level.block.Block;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

final class Pack implements PackResources {
    final Map<ResourceLocation, IoSupplier<InputStream>> files = new TreeMap<>();
    private static final JsonElement SILK = Loot.silk("{\"enchantments\":[{\"enchantment\":\"minecraft:silk_touch\",\"levels\":{\"min\":1}}]}");
    private static final Set<String> told = ConcurrentHashMap.newKeySet();
    private final PackType type;

    Pack(PackType type, List<PackResources> others) {
        this.type = type;
        for (LoadedMod mod : Mods.all) {
            if (type == PackType.CLIENT_RESOURCES) pictures(mod, others);
            else {
                recipes(mod, others);
                drops(mod, others);
                typos(mod, others);
            }
        }
        if (type == PackType.SERVER_DATA) {
            tools(others);
            groups(others);
        }
    }

    private JsonObject vanilla(List<PackResources> others, String path) {
        ResourceLocation file = ResourceLocation.tryParse(path);
        if (file != null) for (PackResources pack : others) {
            IoSupplier<InputStream> data = pack.getResource(type, file);
            if (data == null) continue;
            try (Reader reader = new InputStreamReader(data.get(), StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader).getAsJsonObject();
            } catch (IOException | RuntimeException error) {
                Log.bad("couldn't read " + path + " in " + pack.packId(), error);
            }
        }
        return null;
    }

    private void pictures(LoadedMod mod, List<PackResources> others) {
        if (mod.items.isEmpty() && mod.blocks.isEmpty() && mod.keys.isEmpty()) return;
        JsonObject names = new JsonObject();
        if (!mod.keys.isEmpty()) names.addProperty("key.category." + mod.id + ".keys", LoadedMod.title(mod.id));
        for (ModKey key : mod.keys) names.addProperty(key.label(), key.name);
        Figures figures = new Figures(path -> vanilla(others, path), false);
        for (ModBlock block : mod.blocks) {
            names.addProperty("block." + mod.id + "." + block.path, block.name);
            try {
                figures.block(block);
                Layers.set(block, figures.seen.get(block), figures.borrowed.contains(block));
            } catch (RuntimeException error) {
                Log.bad("couldn't make the pictures of " + block.id(), error);
            }
        }
        Shapes shapes = new Shapes(path -> vanilla(others, path), false);
        for (ModItem item : mod.items) {
            shapes.item(item);
            names.addProperty("item." + mod.id + "." + item.path, item.name);
            byte[] png = ModItem.WORN.contains(item.kind()) ? Pictures.worn(item) : null;
            if (png == null) continue;
            int layer = item.kind().equals("leggings") ? 2 : 1;
            String path = "textures/models/armor/" + mod.id + "/" + item.path + "_layer_" + layer;
            bytes("minecraft", path + ".png", png);
            if (item.like().startsWith("minecraft:leather_")) bytes("minecraft", path + "_overlay.png", Models.clear());
        }
        for (var made : List.of(shapes.files, figures.files)) made.forEach((path, json) -> text(mod.id, path + ".json", json.toString()));
        for (var drawn : List.of(shapes.pictures, figures.pictures)) drawn.forEach((path, file) -> files.put(ResourceLocation.tryBuild(mod.id, "textures/" + path + ".png"), IoSupplier.create(file)));
        text(mod.id, "lang/en_us.json", names.toString());
    }

    private void groups(List<PackResources> others) {
        Groups groups = new Groups("tags/items");
        if (!groups.empty()) for (PackResources pack : others) for (String space : pack.getNamespaces(PackType.SERVER_DATA)) pack.listResources(PackType.SERVER_DATA, space, "tags/items", (file, data) -> {
            try (Reader reader = new InputStreamReader(data.get(), StandardCharsets.UTF_8)) {
                groups.read(file.toString(), JsonParser.parseReader(reader).getAsJsonObject());
            } catch (IOException | RuntimeException error) {
                Log.bad("couldn't read the tag " + file + " in " + pack.packId(), error);
            }
        });
        groups.files().forEach((file, json) -> text(file.substring(0, file.indexOf(':')), file.substring(file.indexOf(':') + 1), json));
    }

    private void drops(LoadedMod mod, List<PackResources> others) {
        for (ModBlock block : mod.blocks) {
            List<ModBlock.Drop> drops = new ArrayList<>();
            for (var drop : block.drops) {
                if (Items.exists(drop.item())) drops.add(drop);
                else if (told.add(block.id() + drop.item())) Log.bad(block.id() + " can't drop " + drop.item() + ", no item called that", null);
            }
            List<String> ground = block.get("grows on");
            if (ground != null) for (String one : ground) {
                boolean tag = one.startsWith("#");
                ResourceLocation file = tag ? ResourceLocation.tryParse(one.substring(1).replace(":", ":tags/blocks/") + ".json") : null;
                if (tag ? file != null && others.stream().anyMatch(pack -> pack.getResource(PackType.SERVER_DATA, file) != null) : Bits.exists("block", one)) continue;
                if (told.add(block.id() + one)) Log.bad(block.id() + " can't grow on " + one + ", no " + (tag ? "tag" : "block") + " called that", null);
            }
            text(mod.id, "loot_tables/blocks/" + block.path + ".json", new Loot(SILK).table(block, drops).toString());
        }
    }

    private void tools(List<PackResources> others) {
        if (Blocks.made.isEmpty()) return;
        List<String> tags = new ArrayList<>();
        for (String tool : ModBlock.TOOLS) tags.add("mineable/" + tool);
        for (String level : ModBlock.LEVELS) if (!level.equals("wood")) tags.add("needs_" + level + "_tool");
        for (String tag : tags) {
            Set<String> like = null;
            JsonArray in = new JsonArray();
            for (ModBlock block : Mods.all.stream().flatMap(mod -> mod.blocks.stream()).toList()) {
                boolean fits;
                if (block.get("tool") != null) {
                    fits = tag.equals("mineable/" + block.get("tool")) || tag.equals("needs_" + block.get("tool level") + "_tool");
                } else if (block.like() != null) {
                    if (like == null) blocksIn("minecraft:" + tag, others, like = new HashSet<>(), new HashSet<>());
                    fits = like.contains(block.like());
                } else {
                    fits = false;
                }
                if (fits) in.add(block.id());
            }
            if (in.isEmpty()) continue;
            tag(tag, in);
        }
        Map<String, JsonArray> kinds = new TreeMap<>();
        for (Block real : Blocks.made) {
            Body body = Body.of(real);
            List<String> all = Kinds.tags(body.block, Blocks.wood(body.block));
            if (body.clear) all.add("impermeable");
            for (String tag : all) kinds.computeIfAbsent(tag, t -> new JsonArray()).add(body.block.id());
        }
        kinds.forEach(this::tag);
    }

    private void tag(String tag, JsonArray in) {
        JsonObject json = new JsonObject();
        json.add("values", in);
        text("minecraft", "tags/blocks/" + tag + ".json", json.toString());
    }

    private static void blocksIn(String tag, List<PackResources> others, Set<String> found, Set<String> seen) {
        if (!seen.add(tag)) return;
        ResourceLocation file = ResourceLocation.tryParse(tag).withPath(path -> "tags/blocks/" + path + ".json");
        for (PackResources pack : others) {
            IoSupplier<InputStream> data = pack.getResource(PackType.SERVER_DATA, file);
            if (data == null) continue;
            try (Reader reader = new InputStreamReader(data.get(), StandardCharsets.UTF_8)) {
                for (JsonElement value : JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("values")) {
                    String id = ModRecipe.full(value.isJsonObject() ? value.getAsJsonObject().get("id").getAsString() : value.getAsString());
                    if (id.startsWith("#")) blocksIn(id.substring(1), others, found, seen);
                    else found.add(id);
                }
            } catch (IOException | RuntimeException error) {
                Log.bad("couldn't read the tag " + tag + " in " + pack.packId(), error);
            }
        }
    }

    private static String problem(ModRecipe recipe, List<PackResources> others) {
        if (!Items.exists(recipe.result)) return "no item called " + recipe.result;
        for (String item : recipe.ingredients()) {
            String missing = missing(item, others);
            if (missing != null) return missing;
        }
        return null;
    }

    private static String missing(String item, List<PackResources> others) {
        if (!item.startsWith("#")) return Items.exists(item) ? null : "no item called " + item;
        ResourceLocation tag = ResourceLocation.tryParse(item.substring(1));
        ResourceLocation file = tag == null ? null : tag.withPath("tags/items/" + tag.getPath() + ".json");
        return file == null || others.stream().noneMatch(p -> p.getResource(PackType.SERVER_DATA, file) != null) ? "no tag called " + item : null;
    }

    private static void typos(LoadedMod mod, List<PackResources> others) {
        for (ModItem item : mod.items) for (String what : List.of("repair", "leftover")) {
            String wanted = item.get(what), missing = wanted == null ? null : missing(wanted, others);
            if (missing != null) item.tell("can't use " + wanted + " for " + (what.equals("repair") ? "repairWith" : what) + "(), " + (wanted.startsWith("#") ? "no tag called that" : "no item called that"));
        }
    }

    private void recipes(LoadedMod mod, List<PackResources> others) {
        for (ModRecipe recipe : mod.recipes) {
            String problem = problem(recipe, others);
            if (problem != null) {
                if (!recipe.told) Log.bad(mod.id + ": skipped the recipe for " + recipe.result + ", " + problem, null);
                recipe.told = true;
                continue;
            }
            text(mod.id, "recipes/" + recipe.id + ".json", old(recipe).toString());
            text(mod.id, "advancements/recipes/" + recipe.id + ".json", oldUnlock(recipe).toString());
        }
    }

    private static JsonObject item(String id) {
        JsonObject json = new JsonObject();
        json.addProperty(id.startsWith("#") ? "tag" : "item", id.startsWith("#") ? id.substring(1) : id);
        return json;
    }

    private static JsonObject old(ModRecipe recipe) {
        JsonObject json = recipe.json();
        JsonObject made = json.getAsJsonObject("result");
        for (String part : List.of("ingredient", "base", "addition")) if (json.has(part)) json.add(part, item(json.get(part).getAsString()));
        if (json.has("base")) json.add("template", new JsonArray());
        if (recipe.kind.equals("smoking") || recipe.kind.equals("blasting")) json.addProperty("cookingtime", 100);
        if (json.has("ingredient")) {
            json.addProperty("result", made.get("id").getAsString());
            if (recipe.kind.equals("stonecutting")) json.addProperty("count", recipe.count);
            return json;
        }
        made.add("item", made.remove("id"));
        if (json.has("ingredients")) {
            JsonArray all = new JsonArray();
            for (JsonElement one : json.getAsJsonArray("ingredients")) all.add(item(one.getAsString()));
            json.add("ingredients", all);
        } else if (json.has("key")) {
            JsonObject key = json.getAsJsonObject("key");
            for (String letter : List.copyOf(key.keySet())) key.add(letter, item(key.get(letter).getAsString()));
        }
        return json;
    }

    private static JsonObject oldUnlock(ModRecipe recipe) {
        JsonObject json = recipe.unlock();
        for (var entry : json.getAsJsonObject("criteria").entrySet()) {
            JsonObject conditions = entry.getValue().getAsJsonObject().getAsJsonObject("conditions");
            if (conditions.has("recipes")) conditions.add("recipe", conditions.remove("recipes"));
            if (!conditions.has("items")) continue;
            JsonObject match = conditions.getAsJsonArray("items").get(0).getAsJsonObject();
            String id = match.remove("items").getAsString();
            if (id.startsWith("#")) match.addProperty("tag", id.substring(1));
            else {
                JsonArray one = new JsonArray();
                one.add(id);
                match.add("items", one);
            }
        }
        return json;
    }

    private void text(String mod, String path, String json) {
        bytes(mod, path, json.getBytes(StandardCharsets.UTF_8));
    }

    private void bytes(String mod, String path, byte[] bytes) {
        files.put(ResourceLocation.tryBuild(mod, path), () -> new ByteArrayInputStream(bytes));
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType type, ResourceLocation id) {
        return type == this.type ? files.get(id) : null;
    }

    @Override
    public void listResources(PackType type, String namespace, String folder, ResourceOutput out) {
        if (type != this.type) return;
        files.forEach((id, file) -> {
            if (id.getNamespace().equals(namespace) && id.getPath().startsWith(folder + "/")) out.accept(id, file);
        });
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        return type == this.type ? files.keySet().stream().map(ResourceLocation::getNamespace).collect(Collectors.toSet()) : Set.of();
    }

    @Override
    public String packId() {
        return "daggry";
    }

    @Override
    public boolean isBuiltin() {
        return true;
    }

    @Override
    public IoSupplier<InputStream> getRootResource(String... path) {
        return null;
    }

    @Override
    public <T> T getMetadataSection(MetadataSectionSerializer<T> type) {
        return null;
    }

    @Override
    public void close() {}
}
