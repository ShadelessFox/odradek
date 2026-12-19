package sh.adelessfox.odradek.ui.editors.stack;

import sh.adelessfox.odradek.serialization.Codec;
import sh.adelessfox.odradek.serialization.CodecOps;

import java.util.List;

/**
 * Represents a path to an editor stack within the editor manager's hierarchy.
 *
 * @param splits the list of splits leading to the target editor stack
 */
public record EditorStackPath(List<Split> splits) {
    public static final Codec<EditorStackPath> CODEC = new Codec<>() {
        @Override
        public <V> V encode(EditorStackPath input, CodecOps<V> ops) {
            return ops.createList(input.splits().stream()
                .map(s -> ops.create(s == Split.FIRST ? 0 : 1)));
        }

        @Override
        public <V> EditorStackPath decode(V input, CodecOps<V> ops) {
            return new EditorStackPath(ops.getListElements(input)
                .map(value -> ops.getNumber(value).intValue() == 0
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
