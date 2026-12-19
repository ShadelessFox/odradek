package sh.adelessfox.odradek.app.ui.tools.bookmarks.settings;

import sh.adelessfox.odradek.app.ui.tools.bookmarks.data.BookmarkKey;
import sh.adelessfox.odradek.serialization.Codec;
import sh.adelessfox.odradek.settings.SettingsKey;

import java.util.List;

public final class BookmarkSettings {
    public static final SettingsKey<List<BookmarkState>> BOOKMARKS =
        SettingsKey.listOf("bookmarks", BookmarkState.CODEC);

    private BookmarkSettings() {
    }

    public sealed interface BookmarkState {
        Codec<BookmarkState> CODEC = new BookmarkStateCodec();

        String name();

        record Bookmark(BookmarkKey key, String name) implements BookmarkState {
        }

        record Folder(String name, List<BookmarkState> children) implements BookmarkState {
        }
    }
}
