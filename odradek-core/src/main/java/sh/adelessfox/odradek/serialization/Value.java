package sh.adelessfox.odradek.serialization;

import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Pattern;

/**
 * An immutable tree of encoded data.
 */
public sealed interface Value {
    enum Null implements Value {
        INSTANCE
    }

    record Bool(boolean value) implements Value {
    }

    record Str(String value) implements Value {
        public Str {
            Objects.requireNonNull(value, "value");
        }
    }

    record Num(String value) implements Value {
        private static final Pattern NUMBER = Pattern.compile("-?(?:0|[1-9][0-9]*)(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?");

        public Num {
            Objects.requireNonNull(value, "value");
            if (!NUMBER.matcher(value).matches()) {
                throw new IllegalArgumentException("Expected a decimal number: " + value);
            }
        }

        public int intValue() {
            return new BigDecimal(value).intValueExact();
        }

        public long longValue() {
            return new BigDecimal(value).longValueExact();
        }

        public float floatValue() {
            return Float.parseFloat(value);
        }

        public double doubleValue() {
            return requireFinite(Double.parseDouble(value));
        }
    }

    record Arr(List<Value> elements) implements Value {
        public Arr {
            elements = List.copyOf(elements);
        }
    }

    record Obj(Map<String, Value> fields) implements Value {
        public Obj {
            var copy = new LinkedHashMap<>(fields);
            if (copy.containsKey(null) || copy.containsValue(null)) {
                throw new IllegalArgumentException("Object fields must not contain null");
            }
            fields = Collections.unmodifiableMap(copy);
        }
    }

    static Value of(boolean value) {
        return new Bool(value);
    }

    static Value of(String value) {
        return new Str(value);
    }

    static Value of(int value) {
        return new Num(Integer.toString(value));
    }

    static Value of(double value) {
        return new Num(Double.toString(requireFinite(value)));
    }

    private static double requireFinite(double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Expected a finite double");
        }
        return value;
    }

    default boolean asBoolean() {
        return switch (this) {
            case Bool(var value) -> value;
            default -> throw expected("a boolean");
        };
    }

    default String asString() {
        return switch (this) {
            case Str(var value) -> value;
            default -> throw expected("a string");
        };
    }

    default Num asNumber() {
        return switch (this) {
            case Num value -> value;
            default -> throw expected("a number");
        };
    }

    default List<Value> asList() {
        return switch (this) {
            case Arr(var elements) -> elements;
            default -> throw expected("a list");
        };
    }

    default Map<String, Value> asMap() {
        return switch (this) {
            case Obj(var fields) -> fields;
            default -> throw expected("an object");
        };
    }

    private IllegalArgumentException expected(String kind) {
        return new IllegalArgumentException("Expected " + kind + ", got " + getClass().getSimpleName());
    }

    static ObjectBuilder objectBuilder() {
        return new ObjectBuilder();
    }

    final class ObjectBuilder {
        private final Map<String, Value> fields = new LinkedHashMap<>();

        private ObjectBuilder() {
        }

        public ObjectBuilder put(String name, Value value) {
            if (fields.containsKey(name)) {
                throw new IllegalArgumentException("Key already exists: " + name);
            }
            fields.put(name, value);
            return this;
        }

        public Obj build() {
            return new Obj(fields);
        }
    }
}
