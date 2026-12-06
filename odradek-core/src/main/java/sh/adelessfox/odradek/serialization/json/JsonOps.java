package sh.adelessfox.odradek.serialization.json;

import com.google.gson.*;
import sh.adelessfox.odradek.serialization.CodecOps;

import java.util.Map;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

public final class JsonOps implements CodecOps<JsonElement> {
    public static final JsonOps INSTANCE = new JsonOps();

    private JsonOps() {
    }

    @Override
    public JsonElement empty() {
        return JsonNull.INSTANCE;
    }

    @Override
    public boolean isEmpty(JsonElement input) {
        return input.isJsonNull();
    }

    @Override
    public JsonElement create(Number value) {
        if ((value instanceof Double || value instanceof Float) && !Double.isFinite(value.doubleValue())) {
            throw new IllegalArgumentException("JSON numbers must be finite: " + value);
        }
        return new JsonPrimitive(value);
    }

    @Override
    public JsonElement create(boolean value) {
        return new JsonPrimitive(value);
    }

    @Override
    public JsonElement create(String value) {
        return new JsonPrimitive(value);
    }

    @Override
    public JsonElement createMap(Stream<Map.Entry<String, JsonElement>> entries) {
        var object = new JsonObject();
        entries.forEach(e -> object.add(e.getKey(), e.getValue()));
        return object;
    }

    @Override
    public JsonElement createList(Stream<JsonElement> elements) {
        var array = new JsonArray();
        elements.forEach(array::add);
        return array;
    }

    @Override
    public Number getNumber(JsonElement input) {
        return input.getAsNumber();
    }

    @Override
    public boolean getBoolean(JsonElement input) {
        if (input instanceof JsonPrimitive primitive && primitive.isBoolean()) {
            return primitive.getAsBoolean();
        }
        throw new IllegalArgumentException("Expected a JSON boolean: " + input);
    }

    @Override
    public String getString(JsonElement input) {
        return input.getAsString();
    }

    @Override
    public Stream<Map.Entry<String, JsonElement>> getMapEntries(JsonElement input) {
        var object = input.getAsJsonObject();
        return object.entrySet().stream();
    }

    @Override
    public boolean isMap(JsonElement input) {
        return input.isJsonObject();
    }

    @Override
    public Stream<JsonElement> getListElements(JsonElement input) {
        var array = input.getAsJsonArray();
        return StreamSupport.stream(array.spliterator(), false);
    }

    @Override
    public boolean isList(JsonElement input) {
        return input.isJsonArray();
    }

    @Override
    public JsonElement copy(JsonElement value) {
        return value.deepCopy();
    }
}
