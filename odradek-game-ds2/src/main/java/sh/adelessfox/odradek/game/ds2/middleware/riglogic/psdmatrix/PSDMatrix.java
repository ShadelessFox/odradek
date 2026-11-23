package sh.adelessfox.odradek.game.ds2.middleware.riglogic.psdmatrix;

import wtf.reversed.toolbox.collect.Floats;
import wtf.reversed.toolbox.collect.Shorts;
import wtf.reversed.toolbox.io.BinaryReader;

import java.io.IOException;

public record PSDMatrix(
    short distinctPSDs,
    Shorts rowIndices,
    Shorts columnIndices,
    Floats values
) {
    public static PSDMatrix read(BinaryReader reader) throws IOException {
        return new PSDMatrix(
            reader.readShort(),
            reader.readShorts(reader.readInt()),
            reader.readShorts(reader.readInt()),
            reader.readFloats(reader.readInt())
        );
    }
}
