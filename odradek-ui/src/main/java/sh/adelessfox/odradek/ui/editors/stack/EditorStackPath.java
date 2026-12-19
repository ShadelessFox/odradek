package sh.adelessfox.odradek.ui.editors.stack;

import sh.adelessfox.odradek.serialization.Codec;
import sh.adelessfox.odradek.serialization.Value;

import java.util.List;

/**
 * Represents a path to an editor stack within the editor manager's hierarchy.
 *
 * @param splits the list of splits leading to the target editor stack
 */
public record EditorStackPath(List<Split> splits) {
    public static final Codec<EditorStackPath> CODEC = new Codec<>() {
        @Override
        public Value encode(EditorStackPath input) {
            return new Value.Arr(input.splits().stream()
                .map(s -> Value.of(s == Split.FIRST ? 0 : 1))
                .toList());
        }

        @Override
        public EditorStackPath decode(Value input) {
            return new EditorStackPath(input.asList().stream()
                .map(value -> value.asNumber().intValue() == 0
                    ? Split.FIRST
                    : Split.SECOND)
                .toList());
        }
    };

    public enum Split {
        FIRST,
        SECOND
    }

    public EditorStackPath {
        splits = List.copyOf(splits);
    }
}
