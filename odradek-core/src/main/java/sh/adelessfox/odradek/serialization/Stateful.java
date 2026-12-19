package sh.adelessfox.odradek.serialization;

public interface Stateful<S> {
    Codec<S> stateCodec();

    S saveState();

    void restoreState(S state);

    default Value savePayload() {
        return stateCodec().encode(saveState());
    }

    default void restorePayload(Value payload) {
        restoreState(stateCodec().decode(payload));
    }
}
