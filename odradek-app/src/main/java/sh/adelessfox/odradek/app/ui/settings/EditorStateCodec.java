package sh.adelessfox.odradek.app.ui.settings;

import sh.adelessfox.odradek.app.ui.settings.ApplicationSettings.EditorState;
import sh.adelessfox.odradek.game.decima.ObjectId;
import sh.adelessfox.odradek.serialization.*;
import sh.adelessfox.odradek.ui.components.Splitter;

import java.util.List;
import java.util.Optional;

final class EditorStateCodec implements Codec<EditorState> {
    private static final Codec<Optional<CodecPayload<?>>> STATE = Codecs.optional(Codecs.PASSTHROUGH);
    private static final Codec<List<ObjectId>> OBJECTS = Codecs.listOf(ObjectId.CODEC);
    private static final Codec<Splitter.Orientation> ORIENTATION = Codecs.enumOf(Splitter.Orientation.class);

    private static final Codec<EditorState.Entry> ENTRY = new Codec<>() {
        @Override
        public <V> V encode(EditorState.Entry input, CodecOps<V> ops) {
            return ops.mapBuilder()
                .put("objectId", ObjectId.CODEC.encode(input.objectId(), ops))
                .put("state", STATE.encode(input.state(), ops))
                .build();
        }

        @Override
        public <V> EditorState.Entry decode(V input, CodecOps<V> ops) {
            if (!ops.isMap(input)) {
                return new EditorState.Entry(ObjectId.CODEC.decode(input, ops), Optional.empty());
            }
            var fields = ops.getMap(input);
            return new EditorState.Entry(
                ObjectId.CODEC.decode(fields.get("objectId"), ops),
                STATE.decode(fields.getOrDefault("state", ops.empty()), ops)
            );
        }
    };

    private static final Codec<EditorState.Editor> TAB = RecordCodecBuilder.<EditorState.Editor>of()
        .field("history", EditorState.Editor::history, Codecs.listOf(ENTRY))
        .field("selection", EditorState.Editor::selection, Codecs.INT)
        .build(EditorState.Editor::new);

    private static final Codec<List<EditorState.Editor>> TABS = Codecs.listOf(TAB);

    @Override
    public <V> V encode(EditorState input, CodecOps<V> ops) {
        return switch (input) {
            case EditorState.Leaf leaf -> ops.mapBuilder()
                .put("type", Codecs.STRING.encode("leaf", ops))
                .put("tabs", TABS.encode(leaf.editors(), ops))
                .put("selection", Codecs.INT.encode(leaf.selection(), ops))
                .build();
            case EditorState.Split split -> ops.mapBuilder()
                .put("type", Codecs.STRING.encode("split", ops))
                .put("orientation", ORIENTATION.encode(split.orientation(), ops))
                .put("proportion", Codecs.DOUBLE.encode(split.proportion(), ops))
                .put("left", encode(split.left(), ops))
                .put("right", encode(split.right(), ops))
                .build();
        };
    }

    @Override
    public <V> EditorState decode(V input, CodecOps<V> ops) {
        var fields = ops.getMap(input);
        var type = Codecs.STRING.decode(fields.get("type"), ops);
        return switch (type) {
            case "leaf" -> new EditorState.Leaf(
                fields.containsKey("tabs")
                    ? TABS.decode(fields.get("tabs"), ops)
                    : OBJECTS.decode(fields.get("objects"), ops).stream()
                    .map(id -> new EditorState.Editor(List.of(new EditorState.Entry(id, Optional.empty())), 0))
                    .toList(),
                Codecs.INT.decode(fields.get("selection"), ops)
            );
            case "split" -> new EditorState.Split(
                decode(fields.get("left"), ops),
                decode(fields.get("right"), ops),
                ORIENTATION.decode(fields.get("orientation"), ops),
                Codecs.DOUBLE.decode(fields.get("proportion"), ops)
            );
            default -> throw new IllegalArgumentException("Unknown EditorState type: " + type);
        };
    }
}
