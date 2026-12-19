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
    public final Value encode(T input) {
        var builder = Value.objectBuilder();
        for (var field : fields) {
            builder.put(field.name(), field.encode(input));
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
        Value encode(T input) {
            return codec.encode(getter.apply(input));
        }

        F decode(Map<String, Value> values) {
            if (!values.containsKey(name)) {
                throw new IllegalArgumentException("Missing required record field: " + name);
            }
            try {
                return codec.decode(values.get(name));
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Invalid record field: " + name, e);
            }
        }
    }
}
