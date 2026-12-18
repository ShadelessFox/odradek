package sh.adelessfox.odradek.serialization;

public interface Stateful<S> {
    Codec<S> stateCodec();

    S saveState(CodecOps<?> ops);

    void restoreState(S state);

    default <V> CodecPayload<V> savePayload(CodecOps<V> ops) {
        return ops.wrap(stateCodec().encode(saveState(ops), ops));
    }

    default void restorePayload(CodecPayload<?> payload) {
        restoreState(payload.decode(stateCodec()));
    }
}
