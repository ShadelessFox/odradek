package sh.adelessfox.odradek.serialization;

public interface Stateful<S> {
    Codec<S> stateCodec();

    S saveState();

    void restoreState(S state);
}
