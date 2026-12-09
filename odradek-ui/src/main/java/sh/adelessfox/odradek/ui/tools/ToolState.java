package sh.adelessfox.odradek.ui.tools;

import sh.adelessfox.odradek.serialization.Codec;
import sh.adelessfox.odradek.serialization.Codecs;
import sh.adelessfox.odradek.serialization.RecordCodecBuilder;

import java.util.List;
import java.util.OptionalInt;

public record ToolState(
    Anchor left,
    Anchor right,
    Anchor bottom,
    boolean showToolNames
) {
    public static final Codec<ToolState> CODEC = RecordCodecBuilder.<ToolState>of()
        .field("left", ToolState::left, Anchor.CODEC)
        .field("right", ToolState::right, Anchor.CODEC)
        .field("bottom", ToolState::bottom, Anchor.CODEC)
        .field("showToolNames", ToolState::showToolNames, Codecs.BOOLEAN)
        .build(ToolState::new);

    public record Anchor(
        Group primary,
        Group secondary,
        Weights weights
    ) {
        static final Codec<Anchor> CODEC = RecordCodecBuilder.<Anchor>of()
            .field("primary", Anchor::primary, Group.CODEC)
            .field("secondary", Anchor::secondary, Group.CODEC)
            .field("weights", Anchor::weights, Weights.CODEC)
            .build(Anchor::new);

        public record Group(List<String> tools, OptionalInt selection) {
            static final Codec<Group> CODEC = RecordCodecBuilder.<Group>of()
                .field("tools", Group::tools, Codecs.listOf(Codecs.STRING))
                .field("selection", Group::selection, Codecs.OPTIONAL_INT)
                .build(Group::new);

            public Group {
                tools = List.copyOf(tools);
            }
        }

        public record Weights(double inner, double outer) {
            static final Codec<Weights> CODEC = RecordCodecBuilder.<Weights>of()
                .field("inner", Weights::inner, Codecs.DOUBLE)
                .field("outer", Weights::outer, Codecs.DOUBLE)
                .build(Weights::new);
        }
    }
}
