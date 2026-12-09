package sh.adelessfox.odradek.serialization;

public final class CodecPayload<V> {
    private final CodecOps<V> ops;
    private final V value;

    CodecPayload(CodecOps<V> ops, V value) {
        this.ops = ops;
        this.value = value;
    }

    CodecOps<V> ops() {
        return ops;
    }

    V copyValue() {
        return ops.copy(value);
    }

    public <T> T decode(Codec<T> codec) {
        return codec.decode(copyValue(), ops);
    }

    public <U> CodecPayload<U> convertTo(CodecOps<U> target) {
        if (target == ops) {
            @SuppressWarnings("unchecked")
            var payload = (CodecPayload<U>) this;
            return payload;
        }
        return target.wrap(ops.convertTo(copyValue(), target));
    }
}
