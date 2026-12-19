package sh.adelessfox.odradek.serialization;

import java.util.*;

public final class Codecs {
    public static final Codec<Value> VALUE = new Codec<>() {
        @Override
        public Value encode(Value input) {
            return input;
        }

        @Override
        public Value decode(Value input) {
            return input;
        }
    };

    public static final Codec<Integer> INT = VALUE.map(value -> value.asNumber().intValue(), Value::of);
    public static final Codec<Boolean> BOOLEAN = VALUE.map(Value::asBoolean, Value::of);
    public static final Codec<Double> DOUBLE = VALUE.map(value -> value.asNumber().doubleValue(), Value::of);
    public static final Codec<String> STRING = VALUE.map(Value::asString, Value::of);

    public static final Codec<OptionalInt> OPTIONAL_INT = new Codec<>() {
        @Override
        public Value encode(OptionalInt input) {
            return input.isPresent() ? INT.encode(input.getAsInt()) : Value.Null.INSTANCE;
        }

        @Override
        public OptionalInt decode(Value input) {
            return input == Value.Null.INSTANCE ? OptionalInt.empty() : OptionalInt.of(INT.decode(input));
        }
    };

    private Codecs() {
    }

    public static <E extends Enum<E>> Codec<E> enumOf(Class<E> type) {
        return STRING.map(name -> Enum.valueOf(type, name), Enum::name);
    }

    public static <T> Codec<Optional<T>> optional(Codec<T> codec) {
        return new Codec<>() {
            @Override
            public Value encode(Optional<T> input) {
                return input.map(codec::encode).orElse(Value.Null.INSTANCE);
            }

            @Override
            public Optional<T> decode(Value input) {
                return input == Value.Null.INSTANCE ? Optional.empty() : Optional.of(codec.decode(input));
            }
        };
    }

    public static <T> Codec<List<T>> listOf(Codec<T> codec) {
        return new Codec<>() {
            @Override
            public Value encode(List<T> input) {
                return new Value.Arr(input.stream().map(codec::encode).toList());
            }

            @Override
            public List<T> decode(Value input) {
                return input == Value.Null.INSTANCE ? List.of() : input.asList().stream().map(codec::decode).toList();
            }
        };
    }

    public static <T> Codec<Map<String, T>> mapOf(Codec<T> codec) {
        return new Codec<>() {
            @Override
            public Value encode(Map<String, T> input) {
                var fields = new LinkedHashMap<String, Value>();
                input.forEach((key, value) -> fields.put(key, codec.encode(value)));
                return new Value.Obj(fields);
            }

            @Override
            public Map<String, T> decode(Value input) {
                if (input == Value.Null.INSTANCE) {
                    return Map.of();
                }
                var fields = new LinkedHashMap<String, T>();
                input.asMap().forEach((key, value) -> fields.put(key, codec.decode(value)));
                return fields;
            }
        };
    }
}
