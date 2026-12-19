package sh.adelessfox.odradek.settings;

import com.google.gson.*;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import sh.adelessfox.odradek.serialization.Value;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

final class ValueTypeAdapter extends TypeAdapter<Value> {
    @Override
    public Value read(JsonReader reader) {
        return readValue(JsonParser.parseReader(reader));
    }

    @Override
    public void write(JsonWriter writer, Value input) throws IOException {
        switch (input) {
            case Value.Null _ -> writer.nullValue();
            case Value.Bool(var value) -> writer.value(value);
            case Value.Str(var value) -> writer.value(value);
            case Value.Num(var token) -> writer.jsonValue(token);
            case Value.Arr(var elements) -> {
                writer.beginArray();
                for (var value : elements) {
                    write(writer, value);
                }
                writer.endArray();
            }
            case Value.Obj(var fields) -> writeObject(writer, fields);
            case null -> writer.nullValue();
        }
    }

    private static Map<String, Value> readObject(JsonObject object) {
        var fields = new LinkedHashMap<String, Value>();
        for (var entry : object.entrySet()) {
            fields.put(entry.getKey(), readValue(entry.getValue()));
        }
        return fields;
    }

    private static Value readValue(JsonElement input) {
        return switch (input) {
            case JsonNull _ -> Value.Null.INSTANCE;
            case JsonPrimitive p when p.isNumber() -> new Value.Num(p.getAsString());
            case JsonPrimitive p when p.isBoolean() -> Value.of(p.getAsBoolean());
            case JsonPrimitive p -> Value.of(p.getAsString());
            case JsonArray a -> new Value.Arr(a.asList().stream().map(ValueTypeAdapter::readValue).toList());
            case JsonObject o -> new Value.Obj(readObject(o));
            default -> throw new IllegalArgumentException("Unsupported JSON value: " + input.getClass().getName());
        };
    }

    private void writeObject(JsonWriter writer, Map<String, Value> fields) throws IOException {
        writer.beginObject();
        for (var entry : fields.entrySet()) {
            writer.name(entry.getKey());
            write(writer, entry.getValue());
        }
        writer.endObject();
    }
}
