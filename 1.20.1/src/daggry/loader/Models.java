package daggry.loader;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemModelShaper;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

final class Models {
    static void refresh() {
        ItemModelShaper models = Minecraft.getInstance().getItemRenderer().getItemModelShaper();
        for (Item item : Hello.items()) models.register(item, new ModelResourceLocation(BuiltInRegistries.ITEM.getKey(item), "inventory"));
        models.rebuildCache();
    }
}
