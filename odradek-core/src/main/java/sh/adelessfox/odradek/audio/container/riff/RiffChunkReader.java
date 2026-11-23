package sh.adelessfox.odradek.audio.container.riff;

import wtf.reversed.toolbox.io.BinaryReader;

import java.io.IOException;

@FunctionalInterface
public interface RiffChunkReader<T extends RiffChunk> {
    T read(BinaryReader reader, int size) throws IOException;
}
