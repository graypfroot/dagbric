package daggry.loader;

import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemModelShaper;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

import java.io.IOException;

final class Models {
    static byte[] clear() {
        try (NativeImage image = new NativeImage(64, 32, true)) {
            return image.asByteArray();
        } catch (IOException error) {
            throw new IllegalStateException(error);
        }
    }

    static void refresh() {
        ItemModelShaper models = Minecraft.getInstance().getItemRenderer().getItemModelShaper();
        for (Item item : Hello.items()) models.register(item, new ModelResourceLocation(BuiltInRegistries.ITEM.getKey(item), "inventory"));
        models.rebuildCache();
    }
}
