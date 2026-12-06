package sh.adelessfox.odradek.serialization;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public interface CodecOps<T> {
    T empty();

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

    default List<T> getList(T input) {
        return getListElements(input).toList();
    }

    Stream<T> getListElements(T input);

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
}
