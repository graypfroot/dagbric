package daggry.loader;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.properties.BlockSetType;

final class Sets {
    static BlockSetType sounding(BlockSetType of, SoundType sound) {
        return new BlockSetType(of.name(), of.canOpenByHand(), of.canOpenByWindCharge(), of.canButtonBeActivatedByArrows(), of.pressurePlateSensitivity(), sound, of.doorClose(), of.doorOpen(), of.trapdoorClose(), of.trapdoorOpen(),
            of.pressurePlateClickOff(), of.pressurePlateClickOn(), of.buttonClickOff(), of.buttonClickOn());
    }
}
