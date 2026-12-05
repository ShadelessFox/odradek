package sh.adelessfox.odradek.serialization;

public interface Codec<T> {
    <V> V encode(T input, CodecOps<V> ops);

    <V> T decode(V input, CodecOps<V> ops);
}
