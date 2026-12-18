package sh.adelessfox.odradek.serialization;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.Collectors;

public final class Codecs {
    public static final Codec<Integer> INT = new Codec<>() {
        @Override
        public <V> V encode(Integer input, CodecOps<V> ops) {
            return ops.create(input);
        }

        @Override
        public <V> Integer decode(V input, CodecOps<V> ops) {
            return ops.getNumber(input).intValue();
        }
    };

    public static final Codec<Boolean> BOOLEAN = new Codec<>() {
        @Override
        public <V> V encode(Boolean input, CodecOps<V> ops) {
            return ops.create(input);
        }

        @Override
        public <V> Boolean decode(V input, CodecOps<V> ops) {
            return ops.getBoolean(input);
        }
    };

    public static final Codec<Double> DOUBLE = new Codec<>() {
        @Override
        public <V> V encode(Double input, CodecOps<V> ops) {
            return ops.create(input);
        }

        @Override
        public <V> Double decode(V input, CodecOps<V> ops) {
            return ops.getNumber(input).doubleValue();
        }
    };

    public static final Codec<String> STRING = new Codec<>() {
        @Override
        public <V> V encode(String input, CodecOps<V> ops) {
            return ops.create(input);
        }

        @Override
        public <V> String decode(V input, CodecOps<V> ops) {
            return ops.getString(input);
        }
    };

    public static final Codec<CodecPayload<?>> PASSTHROUGH = new Codec<>() {
        @Override
        public <V> V encode(CodecPayload<?> input, CodecOps<V> ops) {
            return ops.unwrap(input.convertTo(ops));
        }

        @Override
        public <V> CodecPayload<?> decode(V input, CodecOps<V> ops) {
            return ops.wrap(input);
        }
    };

    public static final Codec<Optional<String>> OPTIONAL_STRING = optional(STRING);

    public static final Codec<OptionalInt> OPTIONAL_INT = new Codec<>() {
        @Override
        public <V> V encode(OptionalInt input, CodecOps<V> ops) {
            return input.isPresent() ? ops.create(input.getAsInt()) : ops.empty();
        }

        @Override
        public <V> OptionalInt decode(V input, CodecOps<V> ops) {
            return ops.isEmpty(input) ? OptionalInt.empty() : OptionalInt.of(ops.getNumber(input).intValue());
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
            public <V> V encode(Optional<T> input, CodecOps<V> ops) {
                return input.map(value -> codec.encode(value, ops)).orElseGet(ops::empty);
            }

            @Override
            public <V> Optional<T> decode(V input, CodecOps<V> ops) {
                return ops.isEmpty(input) ? Optional.empty() : Optional.of(codec.decode(input, ops));
            }
        };
    }

    public static <T> Codec<List<T>> listOf(Codec<T> codec) {
        return new Codec<>() {
            @Override
            public <V> V encode(List<T> input, CodecOps<V> ops) {
                return ops.createList(input.stream().map(value -> codec.encode(value, ops)));
            }

            @Override
            public <V> List<T> decode(V input, CodecOps<V> ops) {
                if (ops.isEmpty(input)) {
                    return List.of();
                }
                return ops.getListElements(input).map(value -> codec.decode(value, ops)).toList();
            }
        };
    }

    public static <T> Codec<Map<String, T>> mapOf(Codec<T> codec) {
        return new Codec<>() {
            @Override
            public <V> V encode(Map<String, T> input, CodecOps<V> ops) {
                return ops.createMap(input.entrySet().stream().map(e -> Map.entry(e.getKey(), codec.encode(e.getValue(), ops))));
            }

            @Override
            public <V> Map<String, T> decode(V input, CodecOps<V> ops) {
                if (ops.isEmpty(input)) {
                    return Map.of();
                }
                return ops.getMapEntries(input).collect(Collectors.toMap(
                    Map.Entry::getKey,
                    e -> codec.decode(e.getValue(), ops)));
            }
        };
    }
}
