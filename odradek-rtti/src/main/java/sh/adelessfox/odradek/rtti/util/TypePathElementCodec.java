package sh.adelessfox.odradek.rtti.util;

import sh.adelessfox.odradek.serialization.Codec;
import sh.adelessfox.odradek.serialization.CodecOps;
import sh.adelessfox.odradek.serialization.Codecs;

final class TypePathElementCodec implements Codec<TypePath.Element> {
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
}
