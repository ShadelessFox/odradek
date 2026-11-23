package sh.adelessfox.odradek.game.ds2.middleware.riglogic;

import wtf.reversed.toolbox.io.BinaryReader;
import wtf.reversed.toolbox.io.BoolFormat;

import java.io.IOException;

public record Configuration(
    CalculationType calculationType,
    boolean loadJoints,
    boolean loadBlendShapes,
    boolean loadAnimatedMaps,
    boolean loadMachineLearnedBehavior
) {
    public static Configuration read(BinaryReader reader) throws IOException {
        return new Configuration(
            CalculationType.values()[reader.readInt()],
            reader.readBool(BoolFormat.BYTE),
            reader.readBool(BoolFormat.BYTE),
            reader.readBool(BoolFormat.BYTE),
            reader.readBool(BoolFormat.BYTE)
        );
    }
}
