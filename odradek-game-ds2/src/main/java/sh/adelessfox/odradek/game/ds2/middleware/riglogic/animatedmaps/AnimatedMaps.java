package sh.adelessfox.odradek.game.ds2.middleware.riglogic.animatedmaps;

import sh.adelessfox.odradek.game.ds2.middleware.riglogic.conditionaltable.ConditionalTable;
import wtf.reversed.toolbox.collect.Shorts;
import wtf.reversed.toolbox.io.BinaryReader;

import java.io.IOException;

public record AnimatedMaps(
    Shorts lods,
    ConditionalTable conditionals
) {
    public static AnimatedMaps read(BinaryReader reader) throws IOException {
        return new AnimatedMaps(
            reader.readShorts(reader.readInt()),
            ConditionalTable.read(reader)
        );
    }
}
