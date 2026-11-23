package sh.adelessfox.odradek.audio.container.wave;

import wtf.reversed.toolbox.collect.Bytes;
import wtf.reversed.toolbox.io.BinaryReader;

import java.io.IOException;

public class WaveFormatExtensible {
    private final int size;
    private final int validBitsPerSample;
    private final int channelMask;
    private final Bytes subFormat;

    public WaveFormatExtensible(BinaryReader reader) throws IOException {
        size = reader.readUnsignedShort();
        validBitsPerSample = reader.readUnsignedShort();
        channelMask = reader.readInt();
        subFormat = reader.readBytes(16);
    }

    public int size() {
        return size;
    }

    public int validBitsPerSample() {
        return validBitsPerSample;
    }

    public int channelMask() {
        return channelMask;
    }

    public Bytes subFormat() {
        return subFormat;
    }
}
