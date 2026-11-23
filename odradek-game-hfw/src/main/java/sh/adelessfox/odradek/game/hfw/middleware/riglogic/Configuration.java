package sh.adelessfox.odradek.game.hfw.middleware.riglogic;

import wtf.reversed.toolbox.io.BinaryReader;

import java.io.IOException;

public record Configuration(
    CalculationType calculationType
) {
    public static Configuration read(BinaryReader reader) throws IOException {
        return new Configuration(
            CalculationType.values()[reader.readInt()]
        );
    }

}
