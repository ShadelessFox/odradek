package sh.adelessfox.odradek.game.decima;

import sh.adelessfox.odradek.rtti.ClassTypeInfo;
import sh.adelessfox.odradek.rtti.data.TypedObject;
import wtf.reversed.toolbox.collect.Ints;
import wtf.reversed.toolbox.hash.HashCode;
import wtf.reversed.toolbox.util.Check;

import java.util.Iterator;
import java.util.List;
import java.util.OptionalInt;

public interface StreamingGraph {
    record Span(int fileIndex, int offset, int length, boolean isPatch) {
        public Span {
            Check.nonNegative(offset, "offset");
            Check.nonNegative(length, "length");
        }

        public long end() {
            return Math.addExact(offset, length);
        }
    }

    record Locator(int fileIndex, long offset) {
        public Locator {
            Check.nonNegative(offset, "offset");
        }
    }

    record Link(OptionalInt group, int index) {
        public Link {
            Check.nonNegative(index, "index");
        }
    }

    interface Group {
        /** Unique identifier of the group. */
        int id();

        int typeStart();

        List<? extends Group> subGroups();

        List<? extends Group> superGroups();

        /** Indices of the root objects in this group. */
        Ints rootIndices();

        /** UUIDs of the root objects in this group. */
        List<? extends TypedObject> rootUuids();

        List<ClassTypeInfo> types();

        List<Span> spans();

        List<Locator> locators();

        Iterator<StreamingGraph.Link> links();

        /** Returns the game-specific resource object that represents this streaming group. */
        TypedObject resource();
    }

    List<ClassTypeInfo> types();

    List<? extends Group> groups();

    List<String> files();

    /** Retrieves the group with the specified ID. */
    Group group(int id);

    Iterator<StreamingGraph.Link> links(int position);

    HashCode checksum();

    /** Returns the game-specific resource object that represents this streaming graph. */
    TypedObject resource();
}
