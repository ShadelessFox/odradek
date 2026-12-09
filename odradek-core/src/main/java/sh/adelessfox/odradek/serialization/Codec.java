package sh.adelessfox.odradek.serialization;

import java.util.function.Function;

public interface Codec<T> {
    <V> V encode(T input, CodecOps<V> ops);

    <V> T decode(V input, CodecOps<V> ops);

    default <U> Codec<U> map(Function<? super T, ? extends U> decode, Function<? super U, ? extends T> encode) {
        return new Codec<>() {
            @Override
            public <V> V encode(U input, CodecOps<V> ops) {
                return Codec.this.encode(encode.apply(input), ops);
            }

            @Override
            public <V> U decode(V input, CodecOps<V> ops) {
                return decode.apply(Codec.this.decode(input, ops));
            }
        };
    }
}
