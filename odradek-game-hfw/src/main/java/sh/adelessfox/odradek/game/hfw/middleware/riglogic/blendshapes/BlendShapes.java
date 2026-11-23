package sh.adelessfox.odradek.game.hfw.middleware.riglogic.blendshapes;

import wtf.reversed.toolbox.collect.Shorts;
import wtf.reversed.toolbox.io.BinaryReader;

import java.io.IOException;

public record BlendShapes(
    Shorts lods,
    Shorts inputIndices,
    Shorts outputIndices
) {
    public static BlendShapes read(BinaryReader reader) throws IOException {
        return new BlendShapes(
            reader.readShorts(reader.readInt()),
            reader.readShorts(reader.readInt()),
            reader.readShorts(reader.readInt())
        );
    }
}
