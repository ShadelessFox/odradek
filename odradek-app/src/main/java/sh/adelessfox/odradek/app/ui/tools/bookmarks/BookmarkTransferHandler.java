package sh.adelessfox.odradek.app.ui.tools.bookmarks;

import sh.adelessfox.odradek.app.ui.tools.bookmarks.data.BookmarkKey;
import sh.adelessfox.odradek.app.ui.tools.bookmarks.data.BookmarkRepository;
import sh.adelessfox.odradek.app.ui.tools.bookmarks.data.FolderId;
import sh.adelessfox.odradek.ui.components.tree.StructuredTree;

import javax.swing.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

final class BookmarkTransferHandler extends TransferHandler {
    private static final DataFlavor FLAVOR = new DataFlavor(Payload.class, "Odradek Bookmarks");

    private final BookmarkRepository bookmarks;
    private final StructuredTree<BookmarkStructure> tree;

    BookmarkTransferHandler(BookmarkRepository bookmarks, StructuredTree<BookmarkStructure> tree) {
        this.bookmarks = bookmarks;
        this.tree = tree;
    }

    @Override
    public int getSourceActions(JComponent c) {
        return MOVE;
    }

    @Override
    protected Transferable createTransferable(JComponent c) {
        var paths = tree.getSelectionPaths();
        if (paths == null) {
            return null;
        }

        var keys = new ArrayList<BookmarkKey>();
        var folders = new ArrayList<FolderId>();

        for (var path : paths) {
            switch (tree.getLastPathComponent(path)) {
                case BookmarkStructure.Bookmark bookmark -> keys.add(bookmark.key());
                case BookmarkStructure.Folder folder -> folders.add(folder.id());
            }
        }

        return new Payload(keys, folders);
    }

    @Override
    public boolean canImport(TransferSupport support) {
        return findDrop(support).isPresent();
    }

    @Override
    public boolean importData(TransferSupport support) {
        var drop = findDrop(support).orElse(null);
        if (drop == null) {
            return false;
        }

        drop.bookmarks().forEach(key -> bookmarks.move(key, drop.target()));
        drop.folders().forEach(id -> bookmarks.moveFolder(id, drop.target()));
        return true;
    }

    private Optional<Drop> findDrop(TransferSupport support) {
        if (!support.isDataFlavorSupported(FLAVOR)) {
            return Optional.empty();
        }

        var target = findDropFolder(support);
        if (target == null) {
            return Optional.empty();
        }

        Payload data;
        try {
            data = (Payload) support.getTransferable().getTransferData(FLAVOR);
        } catch (UnsupportedFlavorException | IOException e) {
            return Optional.empty();
        }

        var folders = new ArrayList<FolderId>();
        for (var folder : data.folders()) {
            if (bookmarks.isDescendant(folder, target)) {
                return Optional.empty();
            }
            if (!bookmarks.getParent(folder).orElseThrow().equals(target)) {
                folders.add(folder);
            }
        }

        var keys = data.bookmarks().stream()
            .filter(key -> !bookmarks.getParent(key).equals(target))
            .toList();
        if (keys.isEmpty() && folders.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new Drop(target, keys, folders));
    }

    private FolderId findDropFolder(TransferSupport support) {
        var path = support.isDrop()
            ? ((JTree.DropLocation) support.getDropLocation()).getPath()
            : tree.getSelectionPath();
        return switch (tree.getLastPathComponent(path)) {
            case BookmarkStructure.Folder folder -> folder.id();
            case BookmarkStructure.Bookmark bookmark -> bookmarks.getParent(bookmark.key());
            case null -> null;
        };
    }

    private record Drop(FolderId target, List<BookmarkKey> bookmarks, List<FolderId> folders) {
    }

    private record Payload(List<BookmarkKey> bookmarks, List<FolderId> folders) implements Transferable {
        Payload {
            bookmarks = List.copyOf(bookmarks);
            folders = List.copyOf(folders);
        }

        @Override
        public DataFlavor[] getTransferDataFlavors() {
            return new DataFlavor[]{FLAVOR};
        }

        @Override
        public boolean isDataFlavorSupported(DataFlavor flavor) {
            return flavor.equals(FLAVOR);
        }

        @Override
        public Object getTransferData(DataFlavor flavor) throws UnsupportedFlavorException {
            if (flavor.equals(FLAVOR)) {
                return this;
            }
            throw new UnsupportedFlavorException(flavor);
        }
    }
}
