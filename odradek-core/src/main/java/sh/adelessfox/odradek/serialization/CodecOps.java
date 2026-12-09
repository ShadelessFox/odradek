package sh.adelessfox.odradek.serialization;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public interface CodecOps<T> {
    T empty();

    default boolean isEmpty(T input) {
        return empty().equals(input);
    }

    default T emptyMap() {
        return createMap(Map.of());
    }

    default T emptyList() {
        return createList(List.of());
    }

    T create(Number value);

    T create(boolean value);

    T create(String value);

    default T createMap(Map<String, T> map) {
        return createMap(map.entrySet().stream());
    }

    T createMap(Stream<Map.Entry<String, T>> entries);

    default T createList(List<T> list) {
        return createList(list.stream());
    }

    T createList(Stream<T> elements);

    Number getNumber(T input);

    boolean getBoolean(T input);

    String getString(T input);

    default Map<String, T> getMap(T input) {
        return getMapEntries(input).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    Stream<Map.Entry<String, T>> getMapEntries(T input);

    boolean isMap(T input);

    default List<T> getList(T input) {
        return getListElements(input).toList();
    }

    Stream<T> getListElements(T input);

    boolean isList(T input);

    default CodecPayload<T> wrap(T value) {
        return new CodecPayload<>(this, copy(value));
    }

    default T unwrap(CodecPayload<?> payload) {
        if (payload.ops() != this) {
            throw new IllegalArgumentException("Payload belongs to different codec ops");
        }
        @SuppressWarnings("unchecked")
        var value = (T) payload.copyValue();
        return value;
    }

    default T copy(T value) {
        return value;
    }

    default <U> U convertTo(T value, CodecOps<U> target) {
        if (target == this) {
            @SuppressWarnings("unchecked")
            var converted = (U) value;
            return converted;
        }
        throw new UnsupportedOperationException("Conversion not supported between " + this + " and " + target);
    }

    default MapBuilder<T> mapBuilder() {
        return new MapBuilder<>(this);
    }

    default ListBuilder<T> listBuilder() {
        return new ListBuilder<>(this);
    }

    final class MapBuilder<T> {
        private final CodecOps<T> ops;
        private final Map<String, T> map;

        public MapBuilder(CodecOps<T> ops) {
            this.ops = ops;
            this.map = new LinkedHashMap<>();
        }

        public MapBuilder<T> put(String key, T value) {
            if (map.putIfAbsent(key, value) != null) {
                throw new IllegalArgumentException("Key already exists: " + key);
            }
            return this;
        }

        public T build() {
            return ops.createMap(map);
        }
    }

    final class ListBuilder<T> {
        private final CodecOps<T> ops;
        private final List<T> list;

        public ListBuilder(CodecOps<T> ops) {
            this.ops = ops;
            this.list = new java.util.ArrayList<>();
        }

        public ListBuilder<T> add(T value) {
            list.add(value);
            return this;
        }

        public T build() {
            return ops.createList(list);
        }
    }
}
