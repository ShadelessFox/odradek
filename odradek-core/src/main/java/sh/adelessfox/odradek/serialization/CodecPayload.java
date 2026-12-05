package sh.adelessfox.odradek.serialization;

public record CodecPayload<V>(CodecOps<V> ops, V value) {
    public <T> T decode(Codec<T> codec) {
        return codec.decode(ops.unwrap(this), ops);
    }

    public <U> CodecPayload<U> convertTo(CodecOps<U> target) {
        return target.wrap(ops.convertTo(value, target));
    }
}
