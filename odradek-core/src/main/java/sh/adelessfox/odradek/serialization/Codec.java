package sh.adelessfox.odradek.serialization;

import java.util.function.Function;

public interface Codec<T> {
    Value encode(T input);

    T decode(Value input);

    default <U> Codec<U> map(Function<? super T, ? extends U> decode, Function<? super U, ? extends T> encode) {
        return new Codec<>() {
            @Override
            public Value encode(U input) {
                return Codec.this.encode(encode.apply(input));
            }

            @Override
            public U decode(Value input) {
                return decode.apply(Codec.this.decode(input));
            }
        };
    }
}
