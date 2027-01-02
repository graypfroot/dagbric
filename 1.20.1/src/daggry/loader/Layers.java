package daggry.loader;

import dagbric.mixin.ItemBlockRenderTypesAccess;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.Block;

import java.util.Map;

final class Layers {
    static void set(ModBlock block, Picture picture, boolean borrowed) {
        Map<Block, RenderType> all = ItemBlockRenderTypesAccess.dagbric$layers();
        RenderType layer = borrowed ? all.get(Blocks.like(block)) : null;
        if (picture != null && picture.glassy()) layer = RenderType.translucent();
        else if (picture != null && picture.holes() && layer == null) layer = RenderType.cutout();
        all.put(Bits.block(block.id()), layer == null ? RenderType.solid() : layer);
    }
}
