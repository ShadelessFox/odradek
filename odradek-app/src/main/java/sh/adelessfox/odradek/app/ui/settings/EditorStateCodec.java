package sh.adelessfox.odradek.app.ui.settings;

import sh.adelessfox.odradek.app.ui.settings.ApplicationSettings.EditorState;
import sh.adelessfox.odradek.game.decima.ObjectId;
import sh.adelessfox.odradek.serialization.Codec;
import sh.adelessfox.odradek.serialization.Codecs;
import sh.adelessfox.odradek.serialization.RecordCodecBuilder;
import sh.adelessfox.odradek.serialization.Value;
import sh.adelessfox.odradek.ui.components.Splitter;

import java.util.List;
import java.util.Optional;

final class EditorStateCodec implements Codec<EditorState> {
    private static final Codec<Optional<Value>> STATE = Codecs.optional(Codecs.VALUE);
    private static final Codec<List<ObjectId>> OBJECTS = Codecs.listOf(ObjectId.CODEC);
    private static final Codec<Splitter.Orientation> ORIENTATION = Codecs.enumOf(Splitter.Orientation.class);

    private static final Codec<EditorState.Entry> ENTRY = new Codec<>() {
        @Override
        public Value encode(EditorState.Entry input) {
            return Value.objectBuilder()
                .put("objectId", ObjectId.CODEC.encode(input.objectId()))
                .put("state", STATE.encode(input.state()))
                .build();
        }

        @Override
        public EditorState.Entry decode(Value input) {
            if (!(input instanceof Value.Obj(var fields))) {
                return new EditorState.Entry(ObjectId.CODEC.decode(input), Optional.empty());
            }
            return new EditorState.Entry(
                ObjectId.CODEC.decode(fields.get("objectId")),
                STATE.decode(fields.getOrDefault("state", Value.Null.INSTANCE))
            );
        }
    };

    private static final Codec<EditorState.Editor> TAB = RecordCodecBuilder.<EditorState.Editor>of()
        .field("history", EditorState.Editor::history, Codecs.listOf(ENTRY))
        .field("selection", EditorState.Editor::selection, Codecs.INT)
        .build(EditorState.Editor::new);

    private static final Codec<List<EditorState.Editor>> TABS = Codecs.listOf(TAB);

    @Override
    public Value encode(EditorState input) {
        return switch (input) {
            case EditorState.Leaf leaf -> Value.objectBuilder()
                .put("type", Value.of("leaf"))
                .put("tabs", TABS.encode(leaf.editors()))
                .put("selection", Value.of(leaf.selection()))
                .build();
            case EditorState.Split split -> Value.objectBuilder()
                .put("type", Value.of("split"))
                .put("orientation", ORIENTATION.encode(split.orientation()))
                .put("proportion", Value.of(split.proportion()))
                .put("left", encode(split.left()))
                .put("right", encode(split.right()))
                .build();
        };
    }

    @Override
    public EditorState decode(Value input) {
        var fields = input.asMap();
        var type = fields.get("type").asString();
        return switch (type) {
            case "leaf" -> new EditorState.Leaf(
                fields.containsKey("tabs")
                    ? TABS.decode(fields.get("tabs"))
                    : OBJECTS.decode(fields.get("objects")).stream()
                    .map(id -> new EditorState.Editor(List.of(new EditorState.Entry(id, Optional.empty())), 0))
                    .toList(),
                fields.get("selection").asNumber().intValue()
            );
            case "split" -> new EditorState.Split(
                decode(fields.get("left")),
                decode(fields.get("right")),
                ORIENTATION.decode(fields.get("orientation")),
                fields.get("proportion").asNumber().doubleValue()
            );
            default -> throw new IllegalArgumentException("Unknown EditorState type: " + type);
        };
    }
}
