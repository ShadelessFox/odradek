package sh.adelessfox.odradek.app.ui.viewers;

import sh.adelessfox.odradek.rtti.util.TypePath;
import sh.adelessfox.odradek.serialization.Codec;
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

    static final Codec<ObjectViewerState> CODEC = RecordCodecBuilder.<ObjectViewerState>of()
        .field("selectionPaths", ObjectViewerState::selectionPaths, Codecs.listOf(TypePath.CODEC))
        .field("expandedPaths", ObjectViewerState::expandedPaths, Codecs.listOf(TypePath.CODEC))
        .field("scroll", ObjectViewerState::scroll, ObjectViewerState.Scroll.CODEC)
        .build(ObjectViewerState::new);
}
