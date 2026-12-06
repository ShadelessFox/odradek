package sh.adelessfox.odradek.app.ui.tools.bookmarks.settings;

import sh.adelessfox.odradek.app.ui.tools.bookmarks.data.BookmarkKey;
import sh.adelessfox.odradek.app.ui.tools.bookmarks.settings.BookmarkSettings.BookmarkState;
import sh.adelessfox.odradek.game.decima.ObjectId;
import sh.adelessfox.odradek.serialization.Codec;
import sh.adelessfox.odradek.serialization.CodecOps;
import sh.adelessfox.odradek.serialization.Codecs;
import sh.adelessfox.odradek.serialization.RecordCodecBuilder;

import java.util.Map;

final class BookmarkStateCodec implements Codec<BookmarkState> {
    private final Codec<BookmarkState.Folder> folderCodec = RecordCodecBuilder.<BookmarkState.Folder>of()
        .field("name", BookmarkState.Folder::name, Codecs.STRING)
        .field("children", BookmarkState.Folder::children, Codecs.listOf(this))
        .build(BookmarkState.Folder::new);

    @Override
    public <V> V encode(BookmarkState input, CodecOps<V> ops) {
        return switch (input) {
            case BookmarkState.Folder folder -> folderCodec.encode(folder, ops);
            case BookmarkState.Bookmark(var key, var name) -> {
                var builder = ops.mapBuilder();
                builder.put("name", Codecs.STRING.encode(name, ops));
                switch (key) {
                    case BookmarkKey.OfGroup(int groupId) -> builder.put("groupId", Codecs.INT.encode(groupId, ops));
                    case BookmarkKey.OfObject(var objectId) -> builder.put("objectId", ObjectId.CODEC.encode(objectId, ops));
                }
                yield builder.build();
            }
        };
    }

    @Override
    public <V> BookmarkState decode(V input, CodecOps<V> ops) {
        var fields = ops.getMap(input);
        if (fields.containsKey("children")) {
            return folderCodec.decode(input, ops);
        }

        var name = Codecs.STRING.decode(field(fields, "name"), ops);
        BookmarkKey key = fields.containsKey("groupId")
            ? new BookmarkKey.OfGroup(Codecs.INT.decode(fields.get("groupId"), ops))
            : new BookmarkKey.OfObject(ObjectId.CODEC.decode(field(fields, "objectId"), ops));
        return new BookmarkState.Bookmark(key, name);
    }

    private static <V> V field(Map<String, V> fields, String name) {
        if (!fields.containsKey(name)) {
            throw new IllegalArgumentException("Missing bookmark field: " + name);
        }
        return fields.get(name);
    }
}
