package sh.adelessfox.odradek.audio.container.at9;

import sh.adelessfox.odradek.audio.container.wave.WaveFormatExtensible;
import wtf.reversed.toolbox.collect.Bytes;
import wtf.reversed.toolbox.io.BinaryReader;

import java.io.IOException;

public final class Atrac9FormatExtensible extends WaveFormatExtensible {
    private final int versionInfo;
    private final Bytes configData;
    private final int reserved;

    public Atrac9FormatExtensible(BinaryReader reader) throws IOException {
        super(reader);

        versionInfo = reader.readInt();
        configData = reader.readBytes(4);
        reserved = reader.readInt();
    }

    public int versionInfo() {
        return versionInfo;
    }

    public Bytes configData() {
        return configData;
    }

    public int reserved() {
        return reserved;
    }
}
