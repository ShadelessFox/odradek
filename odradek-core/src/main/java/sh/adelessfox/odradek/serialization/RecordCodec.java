package sh.adelessfox.odradek.serialization;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

abstract class RecordCodec<T> implements Codec<T> {
    private final List<Field<T, ?>> fields;

    RecordCodec(List<Field<T, ?>> fields) {
        this.fields = fields;
    }

    @Override
    public final <V> V encode(T input, CodecOps<V> ops) {
        var builder = ops.mapBuilder();
        for (var field : fields) {
            builder.put(field.name(), field.encode(input, ops));
        }
        return builder.build();
    }

    static <T, F> Field<T, F> field(
        String name,
        Function<? super T, ? extends F> getter,
        Codec<F> codec,
        List<Field<T, ?>> previous
    ) {
        for (var field : previous) {
            if (field.name().equals(name)) {
                throw new IllegalArgumentException("Duplicate record field: " + name);
            }
        }
        return new Field<>(name, getter, codec);
    }

    record Field<T, F>(String name, Function<? super T, ? extends F> getter, Codec<F> codec) {
        <V> V encode(T input, CodecOps<V> ops) {
            return codec.encode(getter.apply(input), ops);
        }

        <V> F decode(Map<String, V> values, CodecOps<V> ops) {
            if (!values.containsKey(name)) {
                throw new IllegalArgumentException("Missing required record field: " + name);
            }
            try {
                return codec.decode(values.get(name), ops);
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Invalid record field: " + name, e);
            }
        }
    }
}
