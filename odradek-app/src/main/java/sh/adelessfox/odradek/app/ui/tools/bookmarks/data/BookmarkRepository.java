package sh.adelessfox.odradek.app.ui.tools.bookmarks.data;

import sh.adelessfox.odradek.app.ui.tools.bookmarks.settings.BookmarkSettings;
import sh.adelessfox.odradek.app.ui.tools.bookmarks.settings.BookmarkSettings.BookmarkState;
import sh.adelessfox.odradek.event.EventBus;
import sh.adelessfox.odradek.settings.Settings;
import sh.adelessfox.odradek.settings.SettingsEvent;

import java.util.*;

/**
 * A repository of bookmarks.
 */
public final class BookmarkRepository implements AutoCloseable {
    private final EventBus eventBus;
    private final Map<BookmarkKey, Bookmark> bookmarks = new LinkedHashMap<>();
    private final Map<FolderId, Folder> folders = new LinkedHashMap<>();
    private final Map<BookmarkKey, FolderId> bookmarkToParent = new LinkedHashMap<>();
    private final Map<FolderId, FolderId> folderToParent = new LinkedHashMap<>();
    private final FolderId root = FolderId.random();
    private EventBus.Subscription subscription;

    /** Creates an in-memory repository. */
    public BookmarkRepository(EventBus eventBus) {
        this.eventBus = eventBus;
        this.folders.put(root, new Folder(root, "Root"));
    }

    /** Restores bookmarks immediately and saves them with the supplied settings. */
    public BookmarkRepository(Settings settings, EventBus eventBus) {
        this(eventBus);
        deserialize(root, settings.get(BookmarkSettings.BOOKMARKS).value());
        subscription = eventBus.subscribe(SettingsEvent.BeforeSave.class, event -> {
            if (event.settings() == settings) {
                save(settings);
            }
        });
    }

    @Override
    public void close() {
        if (subscription != null) {
            subscription.dispose();
        }
    }

    private void save(Settings settings) {
        List<BookmarkState> state;
        synchronized (this) {
            state = serialize(root);
        }
        settings.get(BookmarkSettings.BOOKMARKS).set(state);
    }

    private List<BookmarkState> serialize(FolderId folderId) {
        var children = new ArrayList<BookmarkState>();
        for (var folder : getAllFoldersInFolder(folderId)) {
            children.add(new BookmarkState.Folder(folder.name(), serialize(folder.id())));
        }
        for (var bookmark : getAllInFolder(folderId)) {
            children.add(new BookmarkState.Bookmark(bookmark.key(), bookmark.name()));
        }
        return List.copyOf(children);
    }

    private void deserialize(FolderId folderId, List<BookmarkState> children) {
        for (var child : children) {
            switch (child) {
                case BookmarkState.Bookmark b -> create(folderId, b.key(), b.name());
                case BookmarkState.Folder f -> deserialize(createFolder(folderId, f.name()), f.children());
            }
        }
    }

    /**
     * Creates a bookmark. Keys are unique across all folders.
     *
     * @param parentFolderId id of the folder to add the bookmark to
     * @param key            object or group to bookmark
     * @param name           name of the bookmark
     * @throws IllegalArgumentException if the folder does not exist or the key is already bookmarked
     */
    public synchronized void create(FolderId parentFolderId, BookmarkKey key, String name) {
        if (!folders.containsKey(parentFolderId)) {
            throw new IllegalArgumentException("Folder with folderId " + parentFolderId + " does not exist");
        }
        if (bookmarks.containsKey(key)) {
            throw new IllegalArgumentException("Bookmark with key " + key + " already exists");
        }
        var bookmark = new Bookmark(key, name);
        bookmarks.put(key, bookmark);
        bookmarkToParent.put(key, parentFolderId);
        eventBus.publish(new BookmarkEvent.BookmarkAdded(bookmark, parentFolderId));
    }

    /**
     * Returns a bookmark for the given object id if it's present in the repository.
     *
     * @param key object id to check
     * @return a bookmark if it exists for the given object id, {@link Optional#empty()} otherwise
     */
    public synchronized Optional<Bookmark> get(BookmarkKey key) {
        return Optional.ofNullable(bookmarks.get(key));
    }

    /**
     * Returns all bookmarks contained in the given folder.
     *
     * @param folderId id of the folder to get bookmarks from
     * @return a list of bookmarks contained in the given folder
     */
    public synchronized List<Bookmark> getAllInFolder(FolderId folderId) {
        return bookmarks.entrySet().stream()
            .filter(entry -> folderId.equals(bookmarkToParent.get(entry.getKey())))
            .map(Map.Entry::getValue)
            .toList();
    }

    /**
     * Returns the parent folder id of the given bookmark.
     *
     * @param key id of the bookmark to get the parent for
     * @return the id of the parent folder
     */
    public synchronized FolderId getParent(BookmarkKey key) {
        return Objects.requireNonNull(bookmarkToParent.get(key));
    }

    /**
     * Updates a bookmark for the given object id in the repository.
     *
     * @param key object id to update the bookmark for
     * @param name     new name of the bookmark
     */
    public synchronized void update(BookmarkKey key, String name) {
        var bookmark = bookmarks.computeIfPresent(key, (_, _) -> new Bookmark(key, name));
        if (bookmark == null) {
            throw new IllegalArgumentException("Bookmark with key " + key + " does not exist");
        }
        eventBus.publish(new BookmarkEvent.BookmarkUpdated(bookmark, getParent(key)));
    }

    /**
     * Moves a bookmark to a different folder in the repository.
     *
     * @param key id of the bookmark to move
     * @param folderId id of the folder to move the bookmark to
     */
    public synchronized void move(BookmarkKey key, FolderId folderId) {
        var bookmark = bookmarks.get(key);
        if (bookmark == null) {
            throw new IllegalArgumentException("Bookmark with key " + key + " does not exist");
        }
        var folder = folders.get(folderId);
        if (folder == null) {
            throw new IllegalArgumentException("Folder with folderId " + folderId + " does not exist");
        }
        var oldFolderId = Objects.requireNonNull(bookmarkToParent.put(key, folderId));
        if (!oldFolderId.equals(folderId)) {
            eventBus.publish(new BookmarkEvent.BookmarkMoved(bookmark, oldFolderId, folderId));
        }
    }

    /**
     * Deletes a bookmark for the given object id in the repository.
     *
     * @param key object id to remove bookmark for
     */
    public synchronized void delete(BookmarkKey key) {
        var bookmark = bookmarks.remove(key);
        if (bookmark == null) {
            throw new IllegalArgumentException("Bookmark with key " + key + " does not exist");
        }
        var parent = Objects.requireNonNull(bookmarkToParent.remove(key));
        eventBus.publish(new BookmarkEvent.BookmarkRemoved(bookmark, parent));
    }

    /**
     * Creates a new folder in the repository.
     *
     * @param parentFolderId id of the parent folder to add the new folder to
     * @param name           name of the new folder
     * @return id of the newly created folder
     */
    public synchronized FolderId createFolder(FolderId parentFolderId, String name) {
        if (!folders.containsKey(parentFolderId)) {
            throw new IllegalArgumentException("Folder with folderId " + parentFolderId + " does not exist");
        }
        var id = FolderId.random();
        var folder = new Folder(id, name);
        folders.put(id, folder);
        folderToParent.put(id, parentFolderId);
        eventBus.publish(new BookmarkEvent.FolderAdded(folder, parentFolderId));
        return id;
    }

    /**
     * Returns a folder for the given folder id if it's present in the repository.
     *
     * @param folderId folder id to check
     * @return a folder if it exists for the given folder id, {@link Optional#empty()} otherwise
     */
    public synchronized Optional<Folder> getFolder(FolderId folderId) {
        return Optional.ofNullable(folders.get(folderId));
    }

    /**
     * Returns all folders contained in the given folder.
     *
     * @param folderId id of the folder to get folders from
     * @return a list of folders contained in the given folder
     */
    public synchronized List<Folder> getAllFoldersInFolder(FolderId folderId) {
        return folders.entrySet().stream()
            .filter(entry -> folderId.equals(folderToParent.get(entry.getKey())))
            .map(Map.Entry::getValue)
            .toList();
    }

    /**
     * Returns the parent folder id of the given folder.
     *
     * @param folderId id of the folder to get the parent for
     * @return the id of the parent folder, {@link Optional#empty()} if the folder is the root folder
     */
    public synchronized Optional<FolderId> getParent(FolderId folderId) {
        return Optional.ofNullable(folderToParent.get(folderId));
    }

    /**
     * Updates a folder for the given folder id in the repository.
     *
     * @param folderId folder id to update the folder for
     * @param name     new name of the folder
     */
    public synchronized void updateFolder(FolderId folderId, String name) {
        if (folderId.equals(rootFolderId())) {
            throw new IllegalArgumentException("Cannot update the root folder");
        }
        var folder = folders.computeIfPresent(folderId, (_, _) -> new Folder(folderId, name));
        if (folder == null) {
            throw new IllegalArgumentException("Folder with folderId " + folderId + " does not exist");
        }
        eventBus.publish(new BookmarkEvent.FolderUpdated(folder, getParent(folderId).orElseThrow()));
    }

    /**
     * Moves a folder to a different parent folder in the repository.
     *
     * @param folderId          id of the folder to move
     * @param newParentFolderId id of the new parent folder to move the folder to
     */
    public synchronized void moveFolder(FolderId folderId, FolderId newParentFolderId) {
        if (folderId.equals(rootFolderId())) {
            throw new IllegalArgumentException("Cannot move the root folder");
        }
        var folder = folders.get(folderId);
        if (folder == null) {
            throw new IllegalArgumentException("Folder with folderId " + folderId + " does not exist");
        }
        var newParentFolder = folders.get(newParentFolderId);
        if (newParentFolder == null) {
            throw new IllegalArgumentException("Folder with folderId " + newParentFolderId + " does not exist");
        }
        if (isDescendant(folderId, newParentFolderId)) {
            throw new IllegalArgumentException("Cannot move folder " + folderId + " into its descendant " + newParentFolderId);
        }
        var oldParentFolder = Objects.requireNonNull(folderToParent.put(folderId, newParentFolderId));
        if (!oldParentFolder.equals(newParentFolderId)) {
            eventBus.publish(new BookmarkEvent.FolderMoved(folder, oldParentFolder, newParentFolderId));
        }
    }

    /**
     * Deletes a folder for the given folder id in the repository.
     * <p>
     * This method also deletes all bookmarks and folders contained in the folder recursively.
     *
     * @param folderId folder id to remove
     */
    public synchronized void deleteFolder(FolderId folderId) {
        if (folderId.equals(rootFolderId())) {
            throw new IllegalArgumentException("Cannot delete the root folder");
        }
        var removed = folders.remove(folderId);
        if (removed == null) {
            throw new IllegalArgumentException("Folder with folderId " + folderId + " does not exist");
        }
        var parent = Objects.requireNonNull(folderToParent.remove(folderId));
        getAllInFolder(folderId).forEach(bookmark -> delete(bookmark.key()));
        getAllFoldersInFolder(folderId).forEach(folder -> deleteFolder(folder.id()));
        eventBus.publish(new BookmarkEvent.FolderRemoved(removed, parent));
    }

    /**
     * Checks if a folder is the same as or a descendant of another folder.
     *
     * @param folderId            id of the folder to check
     * @param potentialDescendant id of the potential descendant folder
     * @return whether the potential descendant is in the subtree rooted at {@code folderId}
     */
    public synchronized boolean isDescendant(FolderId folderId, FolderId potentialDescendant) {
        var current = potentialDescendant;
        while (true) {
            if (current.equals(folderId)) {
                return true;
            }
            var parent = getParent(current);
            if (parent.isEmpty()) {
                return false;
            }
            current = parent.get();
        }
    }

    /**
     * Returns the root folder id of the repository.
     * <p>
     * The id of the root folder is guaranteed to never change during the lifetime of the repository.
     *
     * @return the id of the root folder
     */
    public FolderId rootFolderId() {
        return root;
    }
}
