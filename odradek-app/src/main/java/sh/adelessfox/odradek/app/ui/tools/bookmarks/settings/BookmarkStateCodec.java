package sh.adelessfox.odradek.app.ui.tools.bookmarks.settings;

import sh.adelessfox.odradek.app.ui.tools.bookmarks.data.BookmarkKey;
import sh.adelessfox.odradek.app.ui.tools.bookmarks.settings.BookmarkSettings.BookmarkState;
import sh.adelessfox.odradek.game.decima.ObjectId;
import sh.adelessfox.odradek.serialization.Codec;
import sh.adelessfox.odradek.serialization.Codecs;
import sh.adelessfox.odradek.serialization.RecordCodecBuilder;
import sh.adelessfox.odradek.serialization.Value;

final class BookmarkStateCodec implements Codec<BookmarkState> {
    private final Codec<BookmarkState.Folder> folderCodec = RecordCodecBuilder.<BookmarkState.Folder>of()
        .field("name", BookmarkState.Folder::name, Codecs.STRING)
        .field("children", BookmarkState.Folder::children, Codecs.listOf(this))
        .build(BookmarkState.Folder::new);

    @Override
    public Value encode(BookmarkState input) {
        return switch (input) {
            case BookmarkState.Folder folder -> folderCodec.encode(folder);
            case BookmarkState.Bookmark(var key, var name) -> {
                var builder = Value.objectBuilder().put("name", Value.of(name));
                switch (key) {
                    case BookmarkKey.OfGroup(int groupId) -> builder.put("groupId", Value.of(groupId));
                    case BookmarkKey.OfObject(var objectId) -> builder.put("objectId", ObjectId.CODEC.encode(objectId));
                }
                yield builder.build();
            }
        };
    }

    @Override
    public BookmarkState decode(Value input) {
        var fields = input.asMap();
        if (fields.containsKey("children")) {
            return folderCodec.decode(input);
        }
        var name = fields.get("name").asString();
        var key = fields.containsKey("groupId")
            ? new BookmarkKey.OfGroup(fields.get("groupId").asNumber().intValue())
            : new BookmarkKey.OfObject(ObjectId.CODEC.decode(fields.get("objectId")));
        return new BookmarkState.Bookmark(key, name);
    }
}
