package sh.adelessfox.odradek.app.ui.settings.adapters;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import sh.adelessfox.odradek.app.ui.settings.ApplicationSettings.EditorState;
import sh.adelessfox.odradek.game.decima.ObjectId;
import sh.adelessfox.odradek.serialization.CodecPayload;
import sh.adelessfox.odradek.serialization.json.JsonOps;
import sh.adelessfox.odradek.ui.components.Splitter;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class EditorStateAdapter implements JsonSerializer<EditorState>, JsonDeserializer<EditorState> {
    private static final TypeToken<?> OBJECT_ID_LIST = TypeToken.getParameterized(List.class, ObjectId.class);
    private static final TypeToken<?> EDITOR_LIST = TypeToken.getParameterized(List.class, EditorState.Editor.class);

    @Override
    public EditorState deserialize(
        JsonElement json,
        Type typeOfT,
        JsonDeserializationContext context
    ) throws JsonParseException {
        var object = json.getAsJsonObject();
        var type = object.get("type").getAsString();
        return switch (type) {
            case "leaf" -> {
                List<EditorState.Editor> editors;
                if (object.has("tabs")) {
                    editors = new ArrayList<>();
                    for (var tab : object.getAsJsonArray("tabs")) {
                        var editor = tab.getAsJsonObject();
                        var history = new ArrayList<EditorState.Entry>();
                        for (var entry : editor.getAsJsonArray("history")) {
                            if (entry.isJsonPrimitive()) {
                                var id = context.<ObjectId>deserialize(entry, ObjectId.class);
                                history.add(new EditorState.Entry(id, Optional.empty()));
                            } else {
                                var item = entry.getAsJsonObject();
                                var id = context.<ObjectId>deserialize(item.get("objectId"), ObjectId.class);
                                Optional<CodecPayload<?>> state = Optional.ofNullable(item.get("state"))
                                    .filter(value -> !value.isJsonNull())
                                    .map(JsonOps.INSTANCE::wrap);
                                history.add(new EditorState.Entry(id, state));
                            }
                        }
                        editors.add(new EditorState.Editor(history, editor.get("selection").getAsInt()));
                    }
                } else {
                    var objects = context.<List<ObjectId>>deserialize(object.get("objects"), OBJECT_ID_LIST.getType());
                    editors = objects.stream()
                        .map(id -> new EditorState.Editor(List.of(new EditorState.Entry(id, Optional.empty())), 0))
                        .toList();
                }
                var selection = object.get("selection").getAsInt();
                yield new EditorState.Leaf(editors, selection);
            }
            case "split" -> {
                var left = context.<EditorState>deserialize(object.get("left"), EditorState.class);
                var right = context.<EditorState>deserialize(object.get("right"), EditorState.class);
                var orientation = Splitter.Orientation.valueOf(object.get("orientation").getAsString());
                var proportion = object.get("proportion").getAsDouble();
                yield new EditorState.Split(left, right, orientation, proportion);
            }
            default -> throw new JsonParseException("Unknown EditorState type: " + type);
        };
    }

    @Override
    public JsonElement serialize(EditorState src, Type typeOfSrc, JsonSerializationContext context) {
        var object = new JsonObject();
        switch (src) {
            case EditorState.Leaf leaf -> {
                object.addProperty("type", "leaf");
                object.add("tabs", context.serialize(leaf.editors(), EDITOR_LIST.getType()));
                object.addProperty("selection", leaf.selection());
            }
            case EditorState.Split split -> {
                object.addProperty("type", "split");
                object.addProperty("orientation", split.orientation().name());
                object.addProperty("proportion", split.proportion());
                object.add("left", context.serialize(split.left(), EditorState.class));
                object.add("right", context.serialize(split.right(), EditorState.class));
            }
            default -> throw new JsonParseException("Unknown EditorState type: " + src.getClass().getName());
        }
        return object;
    }
}
