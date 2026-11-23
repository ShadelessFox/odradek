package sh.adelessfox.odradek.game.ds2.middleware.riglogic.conditionaltable;

import wtf.reversed.toolbox.collect.Floats;
import wtf.reversed.toolbox.collect.Shorts;
import wtf.reversed.toolbox.io.BinaryReader;

import java.io.IOException;

public record ConditionalTable(
    Shorts intervalsRemaining,
    Shorts inputIndices,
    Shorts outputIndices,
    Floats fromValues,
    Floats toValues,
    Floats slopeValues,
    Floats cutValues,
    short inputCount,
    short outputCount
) {
    public static ConditionalTable read(BinaryReader reader) throws IOException {
        return new ConditionalTable(
            reader.readShorts(reader.readInt()),
            reader.readShorts(reader.readInt()),
            reader.readShorts(reader.readInt()),
            reader.readFloats(reader.readInt()),
            reader.readFloats(reader.readInt()),
            reader.readFloats(reader.readInt()),
            reader.readFloats(reader.readInt()),
            reader.readShort(),
            reader.readShort()
        );
    }
}
