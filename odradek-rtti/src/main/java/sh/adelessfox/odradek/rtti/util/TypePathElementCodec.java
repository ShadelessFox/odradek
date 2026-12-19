package sh.adelessfox.odradek.rtti.util;

import sh.adelessfox.odradek.serialization.Codec;
import sh.adelessfox.odradek.serialization.Codecs;
import sh.adelessfox.odradek.serialization.Value;

final class TypePathElementCodec implements Codec<TypePath.Element> {
    @Override
    public Value encode(TypePath.Element input) {
        return switch (input) {
            case TypePath.Element.Attr attr -> {
                var builder = Value.objectBuilder()
                    .put("parent", Value.of(attr.parent()))
                    .put("attr", Value.of(attr.attr()));
                attr.group().ifPresent(group -> builder.put("group", Value.of(group)));
                yield builder.build();
            }
            case TypePath.Element.Index index -> Value.objectBuilder()
                .put("parent", Value.of(index.parent()))
                .put("index", Value.of(index.index()))
                .build();
        };
    }

    @Override
    public TypePath.Element decode(Value input) {
        var map = input.asMap();
        if (map.containsKey("index")) {
            return new TypePath.Element.Index(
                map.get("parent").asString(),
                map.get("index").asNumber().intValue());
        } else {
            return new TypePath.Element.Attr(
                map.get("parent").asString(),
                Codecs.optional(Codecs.STRING).decode(map.getOrDefault("group", Value.Null.INSTANCE)),
                map.get("attr").asString());
        }
    }
}
