package sh.adelessfox.odradek.app.ui.viewers;

import sh.adelessfox.odradek.rtti.util.TypePath;
import sh.adelessfox.odradek.serialization.Codec;
import sh.adelessfox.odradek.serialization.CodecOps;
import sh.adelessfox.odradek.serialization.Codecs;
import sh.adelessfox.odradek.serialization.RecordCodecBuilder;

import java.util.List;

public record ObjectViewerState(
    List<TypePath> selectionPaths,
    List<TypePath> expandedPaths,
    Scroll scroll
) {
    public record Scroll(int x, int y) {
        static final Codec<Scroll> CODEC = RecordCodecBuilder.<Scroll>of()
            .field("x", Scroll::x, Codecs.INT)
            .field("y", Scroll::y, Codecs.INT)
            .build(Scroll::new);
    }

    private static final Codec<TypePath.Element> ELEMENT_CODEC = new Codec<>() {
        @Override
        public <V> V encode(TypePath.Element input, CodecOps<V> ops) {
            return switch (input) {
                case TypePath.Element.Attr attr -> {
                    var builder = ops.mapBuilder()
                        .put("parent", ops.create(attr.parent()))
                        .put("attr", ops.create(attr.attr()));
                    attr.group().ifPresent(group -> builder.put("group", ops.create(group)));
                    yield builder.build();
                }
                case TypePath.Element.Index index -> ops.mapBuilder()
                    .put("parent", ops.create(index.parent()))
                    .put("index", ops.create(index.index()))
                    .build();
            };
        }

        @Override
        public <V> TypePath.Element decode(V input, CodecOps<V> ops) {
            var map = ops.getMap(input);
            if (map.containsKey("index")) {
                return new TypePath.Element.Index(
                    ops.getString(map.get("parent")),
                    ops.getNumber(map.get("index")).intValue());
            } else {
                return new TypePath.Element.Attr(
                    ops.getString(map.get("parent")),
                    Codecs.OPTIONAL_STRING.decode(map.getOrDefault("group", ops.empty()), ops),
                    ops.getString(map.get("attr")));
            }
        }
    };

    private static final Codec<TypePath> PATH_CODEC = Codecs.listOf(ELEMENT_CODEC).map(TypePath::new, TypePath::elements);

    static final Codec<ObjectViewerState> CODEC = RecordCodecBuilder.<ObjectViewerState>of()
        .field("selectionPaths", ObjectViewerState::selectionPaths, Codecs.listOf(PATH_CODEC))
        .field("expandedPaths", ObjectViewerState::expandedPaths, Codecs.listOf(PATH_CODEC))
        .field("scroll", ObjectViewerState::scroll, ObjectViewerState.Scroll.CODEC)
        .build(ObjectViewerState::new);
}
