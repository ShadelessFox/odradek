package sh.adelessfox.odradek.game.ds2.middleware.riglogic;

import wtf.reversed.toolbox.io.BinaryReader;

import java.io.IOException;

public record RigMetrics(
    short lodCount,
    short guiControlCount,
    short rawControlCount,
    short psdControlCount,
    short mlControlCount,
    short jointAttributeCount,
    short blendShapeCount,
    short animatedMapCount
) {
    public static RigMetrics read(BinaryReader reader) throws IOException {
        return new RigMetrics(
            reader.readShort(),
            reader.readShort(),
            reader.readShort(),
            reader.readShort(),
            reader.readShort(),
            reader.readShort(),
            reader.readShort(),
            reader.readShort()
        );
    }
}
