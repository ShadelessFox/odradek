package sh.adelessfox.odradek.app.ui.viewers;

import sh.adelessfox.odradek.app.ui.ApplicationDataKeys;
import sh.adelessfox.odradek.app.ui.component.PreviewManager;
import sh.adelessfox.odradek.app.ui.editors.ObjectEditorInput;
import sh.adelessfox.odradek.app.ui.viewers.menu.ObjectMenu;
import sh.adelessfox.odradek.data.DataContext;
import sh.adelessfox.odradek.game.Game;
import sh.adelessfox.odradek.rtti.data.TypedObject;
import sh.adelessfox.odradek.rtti.util.TypePath;
import sh.adelessfox.odradek.serialization.Codec;
import sh.adelessfox.odradek.serialization.CodecOps;
import sh.adelessfox.odradek.serialization.Stateful;
import sh.adelessfox.odradek.settings.Settings;
import sh.adelessfox.odradek.ui.Focusable;
import sh.adelessfox.odradek.ui.Viewer;
import sh.adelessfox.odradek.ui.actions.Actions;
import sh.adelessfox.odradek.ui.components.tree.*;
import sh.adelessfox.odradek.ui.data.DataKeys;
import sh.adelessfox.odradek.ui.editors.EditorManager;
import wtf.reversed.toolbox.util.Check;

import javax.swing.*;
import javax.swing.tree.TreePath;
import javax.swing.tree.TreeSelectionModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.Optional;

public final class ObjectViewer implements Viewer, Focusable, Stateful<ObjectViewerState> {
    public static final class Provider implements Viewer.Provider<TypedObject> {
        @Override
        public Viewer create(TypedObject object, Game game, Optional<?> selection, DataContext parentContext) {
            return new ObjectViewer(object, game, selection, parentContext);
        }

        @Override
        public String id() {
            return "object";
        }

        @Override
        public String name() {
            return "Object";
        }

        @Override
        public Optional<String> icon() {
            return Optional.of("fugue:blue-document");
        }
    }

    private final TypedObject object;
    private final Game game;
    private final DataContext parentContext;
    private final EditorManager editorManager;
    private final Settings settings;
    private StructuredTree<ObjectStructure> tree;
    private Object selection;

    public ObjectViewer(TypedObject object, Game game, Optional<?> selection, DataContext parentContext) {
        this.object = object;
        this.game = game;
        this.parentContext = parentContext;
        this.editorManager = parentContext.require(DataKeys.EDITOR_MANAGER);
        this.settings = parentContext.require(ApplicationDataKeys.SETTINGS);
        this.selection = selection.orElse(null);
    }

    @Override
    public JComponent createComponent() {
        tree = createObjectTree(game, object);
        return new JScrollPane(tree);
    }

    @Override
    public void activate() {
        if (selection instanceof TypePath path) {
            SwingUtilities.invokeLater(() -> selectPath(tree, path));
            selection = null;
        }
    }

    @Override
    public boolean isFocused() {
        return tree.isFocusOwner();
    }

    @Override
    public void setFocus() {
        tree.requestFocusInWindow();
    }

    private StructuredTree<ObjectStructure> createObjectTree(Game game, TypedObject object) {
        var tree = new TitledTree<>(new ObjectStructure.Compound(game, object.getType(), object), parentContext);
        tree.getSelectionModel().setSelectionMode(TreeSelectionModel.SINGLE_TREE_SELECTION);
        tree.setRootVisible(false);
        tree.setShowsRootHandles(true);
        tree.setTransferHandler(new ObjectViewerTransferHandler());
        tree.setLabelProvider(new ObjectViewerLabelProvider(settings));
        tree.setTitleProvider(e -> e instanceof ObjectStructure.Attr attr ? attr.group() : Optional.empty());
        tree.addActionListener(TreeActionListener.treePathClickedAdapter(event -> {
            var component = event.getLastPathComponent();
            if (!(component instanceof ObjectStructure node)) {
                return;
            }
            ObjectEditorInput.fromLink(game, node.value()).ifPresent(input -> {
                editorManager.findEditor(tree).ifPresent(editor -> editorManager.navigate(editor, input));
            });
        }));

        var context = tree.getDataContext();
        context.put(DataKeys.GAME, game);
        Actions.installContextMenu(tree, ObjectMenu.ID, context);

        PreviewManager.install(tree, game, new ObjectViewerPreviewProvider(settings));

        return tree;
    }

    // region State
    @Override
    public Codec<ObjectViewerState> stateCodec() {
        return ObjectViewerState.CODEC;
    }

    @Override
    public ObjectViewerState saveState(CodecOps<?> ops) {
        var selectionPaths = new ArrayList<TypePath>();
        var selection = tree.getSelectionPaths();
        if (selection != null) {
            for (TreePath path : selection) {
                selectionPaths.add(typePathFromTreePath(path));
            }
        }

        var expandedPaths = new ArrayList<TypePath>();
        var root = new TreePath(tree.getModel().getRoot());
        for (var it = tree.getExpandedDescendants(root); it.hasMoreElements(); ) {
            var path = it.nextElement();
            if (!path.equals(root)) {
                expandedPaths.add(typePathFromTreePath(path));
            }
        }

        var viewport = (JViewport) tree.getParent();
        var position = viewport.getViewPosition();
        var scroll = new ObjectViewerState.Scroll(position.x, position.y);

        return new ObjectViewerState(selectionPaths, expandedPaths, scroll);
    }

    @Override
    public void restoreState(ObjectViewerState state) {
        var selectionPaths = state.selectionPaths().stream()
            .flatMap(path -> findNode(tree, path).stream())
            .toList();
        var expandedPaths = state.expandedPaths().stream()
            .flatMap(path -> findNode(tree, path).stream())
            .toList();

        var expandsSelectedPaths = tree.getExpandsSelectedPaths();
        try {
            tree.setExpandsSelectedPaths(false);
            expandedPaths.forEach(tree::expandPath);
            tree.setSelectionPaths(selectionPaths.toArray(TreePath[]::new));
        } finally {
            tree.setExpandsSelectedPaths(expandsSelectedPaths);
        }

        var viewport = (JViewport) tree.getParent();
        viewport.setViewPosition(new Point(state.scroll().x(), state.scroll().y()));
    }
    // endregion

    // region Paths
    private static TypePath typePathFromTreePath(TreePath path) {
        var builder = TypePath.builder();
        for (Object element : path.getPath()) {
            if (element instanceof TreeItem<?> item) {
                element = item.getValue();
            }
            switch ((ObjectStructure) element) {
                case ObjectStructure.Compound _ ->
                    Check.state(builder.isEmpty(), "TypePath must start with a compound");
                case ObjectStructure.Attr attr -> builder.attr(
                    attr.info().name(),
                    attr.attr().group(),
                    attr.attr().name());
                case ObjectStructure.Index index -> builder.index(
                    index.info().name(),
                    index.index());
            }
        }
        return builder.build();
    }

    private static void selectPath(StructuredTree<ObjectStructure> tree, TypePath selection) {
        findNode(tree, selection).ifPresent(path -> {
            tree.setSelectionPath(path);
            tree.scrollRowToVisible(tree.getRowForPath(path));
        });
    }

    private static Optional<TreePath> findNode(StructuredTree<ObjectStructure> tree, TypePath selection) {
        var model = tree.getModel();
        var node = model.getRoot();
        var path = new TreePath(node);

        for (TypePath.Element element : selection.elements()) {
            Optional<TreeItem<ObjectStructure>> item = switch (element) {
                case TypePath.Element.Attr attr -> findAttrNode(model, node, attr);
                case TypePath.Element.Index index -> findIndexNode(model, node, index);
            };

            if (item.isPresent()) {
                node = item.orElseThrow();
                path = path.pathByAddingChild(node);
            } else {
                return Optional.empty();
            }
        }

        return Optional.of(path);
    }

    private static Optional<TreeItem<ObjectStructure>> findAttrNode(
        StructuredTreeModel<ObjectStructure> model,
        Object node,
        TypePath.Element.Attr attr
    ) {
        return model.findChild(
            node,
            s -> s instanceof ObjectStructure.Attr o
                && attr.parent().equals(o.info().name())
                && attr.group().equals(o.attr().group())
                && attr.attr().equals(o.attr().name()));
    }

    private static Optional<TreeItem<ObjectStructure>> findIndexNode(
        StructuredTreeModel<ObjectStructure> model,
        Object node,
        TypePath.Element.Index index
    ) {
        return model.findChild(
            node,
            s -> s instanceof ObjectStructure.Index o
                && index.parent().equals(o.info().name())
                && index.index() == o.index());
    }
    // endregion
}
