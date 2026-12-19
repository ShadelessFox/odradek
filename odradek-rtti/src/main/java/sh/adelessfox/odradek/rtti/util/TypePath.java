package sh.adelessfox.odradek.rtti.util;

import sh.adelessfox.odradek.rtti.ClassAttrInfo;
import sh.adelessfox.odradek.rtti.ClassTypeInfo;
import sh.adelessfox.odradek.rtti.ContainerTypeInfo;
import sh.adelessfox.odradek.serialization.Codec;
import sh.adelessfox.odradek.serialization.Codecs;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public record TypePath(List<Element> elements) {
    public static final Codec<TypePath> CODEC =
        Codecs.listOf(new TypePathElementCodec()).map(TypePath::new, TypePath::elements);

    public sealed interface Element {
        record Attr(String parent, Optional<String> group, String attr) implements Element {
        }

        record Index(String parent, int index) implements Element {
        }
    }

    public TypePath {
        elements = List.copyOf(elements);
    }

    public static Builder builder() {
        return new Builder();
    }

    @Override
    public String toString() {
        var buf = new StringBuilder("o");
        for (Element element : elements) {
            switch (element) {
                case Element.Attr(_, _, var attr) -> buf.append('.').append(attr);
                case Element.Index(_, int index) -> buf.append('[').append(index).append(']');
            }
        }
        return buf.toString();
    }

    public static final class Builder {
        private final List<Element> elements = new ArrayList<>();

        private Builder() {
        }

        public void attr(ClassTypeInfo type, ClassAttrInfo attr) {
            attr(type.name(), attr.group(), attr.name());
        }

        public void attr(String parent, Optional<String> group, String attr) {
            elements.add(new Element.Attr(parent, group, attr));
        }

        public void index(ContainerTypeInfo type, int index) {
            index(type.name(), index);
        }

        public void index(String parent, int index) {
            elements.add(new Element.Index(parent, index));
        }

        public void pop() {
            elements.removeLast();
        }

        public boolean isEmpty() {
            return elements.isEmpty();
        }

        public TypePath build() {
            return new TypePath(elements);
        }
    }

}
