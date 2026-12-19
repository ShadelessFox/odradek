package sh.adelessfox.odradek.ui.editors.stack;

import sh.adelessfox.odradek.data.DataContext;
import sh.adelessfox.odradek.data.DataContextOwner;
import sh.adelessfox.odradek.data.DataKey;
import sh.adelessfox.odradek.serialization.CodecOps;
import sh.adelessfox.odradek.ui.actions.Actions;
import sh.adelessfox.odradek.ui.data.DataKeys;
import sh.adelessfox.odradek.ui.editors.Editor;
import sh.adelessfox.odradek.ui.editors.EditorInput;
import sh.adelessfox.odradek.ui.editors.EditorManager;
import sh.adelessfox.odradek.ui.editors.EditorSite;
import sh.adelessfox.odradek.ui.editors.actions.EditorMenu;
import sh.adelessfox.odradek.ui.editors.stack.dnd.EditorStackDropOverlay;
import sh.adelessfox.odradek.ui.editors.stack.dnd.EditorStackDropTarget;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

public final class EditorStackManager implements EditorManager {
    private static final Integer OVERLAY_LAYER = JLayeredPane.POPUP_LAYER - 1;

    private static final int MOUSE_BACK_BUTTON = 4;
    private static final int MOUSE_FORWARD_BUTTON = 5;

    private final EditorStackContainer root;
    private final DataContext dataContext;
    private final EditorSite sharedSite;
    private final CodecOps<?> ops;

    private EditorStackDropOverlay overlay;

    public EditorStackManager(DataContext dataContext, CodecOps<?> ops) {
        this.dataContext = dataContext;
        this.ops = ops;
        sharedSite = new EditorSite() {
            @Override
            public EditorManager getManager() {
                return EditorStackManager.this;
            }

            @Override
            public DataContext getDataContext() {
                return dataContext;
            }
        };
        root = new EditorStackContainer(this, createStack());
        root.addHierarchyListener(new HierarchyListener() {
            @Override
            public void hierarchyChanged(HierarchyEvent e) {
                if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                    root.removeHierarchyListener(this);
                    root.layoutContainer();
                }
            }
        });

        // TODO Make a part of the actions system eventually.
        AWTEventListener listener = event -> {
            if (!(event instanceof MouseEvent me)
                || me.getID() != MouseEvent.MOUSE_PRESSED
                || me.getButton() != MOUSE_BACK_BUTTON && me.getButton() != MOUSE_FORWARD_BUTTON
                || !(me.getSource() instanceof Component source)
                || !SwingUtilities.isDescendingFrom(source, root)
            ) {
                return;
            }
            EditorHistory history;
            if (source instanceof EditorHistory history1) {
                history = history1;
            } else {
                history = (EditorHistory) SwingUtilities.getAncestorOfClass(EditorHistory.class, source);
            }
            if (history == null) {
                return;
            }
            if (me.getButton() == MOUSE_BACK_BUTTON) {
                history.back();
            } else {
                history.forward();
            }
            me.consume();
        };
        root.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.DISPLAYABILITY_CHANGED) == 0) {
                return;
            }
            if (root.isDisplayable()) {
                Toolkit.getDefaultToolkit().addAWTEventListener(listener, AWTEvent.MOUSE_EVENT_MASK);
            } else {
                Toolkit.getDefaultToolkit().removeAWTEventListener(listener);
            }
        });
    }

    @Override
    public void openEditor(EditorInput input) {
        openEditor(input, Activation.REVEAL_AND_FOCUS);
    }

    @Override
    public void openEditor(EditorInput input, Activation activation) {
        openEditor(input, findActiveEditorStack(), activation);
    }

    @Override
    public void openEditor(EditorInput input, EditorStack stack, Activation activation) {
        var history = findEditorHistory(e -> input.representsSameInput(e.getInput())).orElse(null);
        if (history == null) {
            openEditorInNewTab(input, stack, activation);
        } else {
            reveal(history, activation);
        }
    }

    @Override
    public void openEditorInNewTab(EditorInput input) {
        openEditorInNewTab(input, findActiveEditorStack(), Activation.REVEAL_AND_FOCUS);
    }

    @Override
    public void openEditorInNewTab(EditorInput input, EditorStack stack, Activation activation) {
        openEditorInNewTab(new History(List.of(new HistoryEntry(input)), 0), stack, activation);
    }

    @Override
    public void openEditorInNewTab(History state, EditorStack stack, Activation activation) {
        var entries = state.entries().stream().map(entry -> {
            var component = createEditorComponent(entry.input());
            component.pendingState = entry.state();
            return component;
        }).toList();
        var history = new EditorHistory(entries, state.selection());
        int index = activation == Activation.NO ? stack.getTabCount() : stack.getSelectedIndex() + 1;
        stack.insertEditor(history.current().editor.getInput(), history, index);
        reveal(history, activation);
    }

    @Override
    public Optional<History> getHistory(Editor editor) {
        return findEditorHistory(e -> e == editor).map(EditorHistory::snapshot);
    }

    private static void reveal(EditorHistory history, Activation activation) {
        var stack = history.getEditorStack();
        if (activation != Activation.NO && stack.getSelectedComponent() != history) {
            // Prevents focus from being transferred if not required
            stack.setFocusable(false);
            stack.setSelectedComponent(history);
            stack.setFocusable(true);
        }

        if (activation == Activation.REVEAL_AND_FOCUS) {
            history.current().editor.setFocus();
        }
    }

    @Override
    public void navigate(Editor source, EditorInput input) {
        findEditorHistory(e -> e == source).ifPresent(e -> e.navigate(createEditorComponent(input)));
    }

    @Override
    public void openEditor(Editor oldEditor, EditorInput newInput) {
        forEachEditor(root, history -> history.find(oldEditor).map(oldComponent -> {
            var newComponent = createEditorComponent(newInput);
            newComponent.pendingState = oldComponent.pendingState;
            history.replace(oldComponent, newComponent);
            return true;
        }));
    }

    @Override
    public Optional<Editor> findEditor(Predicate<EditorInput> predicate) {
        return findEditorHistory(e -> predicate.test(e.getInput())).map(e -> e.current().editor);
    }

    @Override
    public Optional<Editor> findEditor(EditorInput input) {
        return findEditorHistory(e -> input.representsSameInput(e.getInput())).map(e -> e.current().editor);
    }

    @Override
    public Optional<Editor> findEditor(JComponent component) {
        if (component instanceof EditorComponent ec) {
            return Optional.of(ec.editor);
        }
        EditorComponent ec = (EditorComponent) SwingUtilities.getAncestorOfClass(EditorComponent.class, component);
        if (ec != null) {
            return Optional.of(ec.editor);
        }
        if (component instanceof EditorHistory history) {
            return Optional.of(history.current().editor);
        }
        var history = (EditorHistory) SwingUtilities.getAncestorOfClass(EditorHistory.class, component);
        if (history != null) {
            return Optional.of(history.current().editor);
        }
        return Optional.empty();
    }

    @Override
    public List<Editor> getEditors() {
        List<Editor> editors = new ArrayList<>();
        forEachEditor(root, component -> {
            editors.add(component.current().editor);
            return Optional.empty();
        });
        return List.copyOf(editors);
    }

    @Override
    public List<Editor> getEditors(EditorStack stack) {
        List<Editor> editors = new ArrayList<>();
        forEachEditor(stack, component -> {
            editors.add(component.current().editor);
            return Optional.empty();
        });
        return List.copyOf(editors);
    }

    @Override
    public Optional<EditorStackPath> findEditorPath(Component component) {
        return findEditorStack(component)
            .filter(stack -> stack.getSelectedIndex() >= 0)
            .map(root::pathTo);
    }

    @Override
    public Optional<Editor> getEditor(EditorStackPath path) {
        return root.resolve(path).flatMap(EditorStack::getSelectedEditor);
    }

    @Override
    public void closeEditor(Editor editor) {
        findEditorHistory(e -> e == editor).ifPresent(history -> {
            var stack = history.getEditorStack();
            stack.remove(history);
            history.dispose();
        });
    }

    @Override
    public EditorStackContainer getComponent() {
        return root;
    }

    EditorStack createStack() {
        EditorStack stack = new EditorStack(this);
        var context = new DataContext() {
            @Override
            protected <T> Lookup<T> lookup(DataKey<T> key) {
                var local = super.lookup(key);
                if (!local.isMissing()) {
                    return local;
                }
                var editor = getSelectedEditor(stack)
                    .map(e -> e.current().editor)
                    .orElse(null);
                if (editor instanceof DataContextOwner owner) {
                    var result = lookupIn(owner.getDataContext(), key);
                    if (!result.isMissing()) {
                        return result;
                    }
                }
                return lookupIn(dataContext, key);
            }
        };
        context.put(DataKeys.EDITOR_MANAGER, this);
        context.put(DataKeys.EDITOR_STACK, stack);
        context.compute(DataKeys.EDITOR, () -> getSelectedEditor(stack).map(e -> e.current().editor).orElse(null));
        context.compute(DataKeys.SELECTION, () -> getSelectedEditor(stack).map(e -> e.current().editor).orElse(null));
        context.compute(DataKeys.SELECTION_LIST, () -> getSelectedEditor(stack).map(e -> List.<Object>of(e.current().editor)).orElse(null));
        Actions.installContextMenu(stack, EditorMenu.ID, context);

        var listener = new EditorDragSourceListener(stack);
        stack.addMouseListener(listener);
        stack.addMouseMotionListener(listener);

        return stack;
    }

    private static Optional<EditorHistory> getSelectedEditor(EditorStack stack) {
        return Optional.ofNullable(stack.getSelectedComponent()).map(EditorHistory.class::cast);
    }

    private EditorStack findActiveEditorStack() {
        var focusOwner = KeyboardFocusManager.getCurrentKeyboardFocusManager().getPermanentFocusOwner();
        return findEditorStack(focusOwner).orElseGet(() -> findFirstEditorStack(root));
    }

    private Optional<EditorStack> findEditorStack(Component component) {
        var stack = component instanceof EditorStack editorStack
            ? editorStack
            : (EditorStack) SwingUtilities.getAncestorOfClass(EditorStack.class, component);
        return Optional.ofNullable(stack).filter(s -> SwingUtilities.isDescendingFrom(s, root));
    }

    private EditorStack findFirstEditorStack(EditorStackContainer container) {
        if (container.isLeaf()) {
            return container.getEditorStack();
        } else {
            return findFirstEditorStack(container.getLeftContainer());
        }
    }

    private Optional<EditorHistory> findEditorHistory(Predicate<Editor> predicate) {
        return forEachEditor(root, component -> {
            if (predicate.test(component.current().editor)) {
                return Optional.of(component);
            }
            return Optional.empty();
        });
    }

    private EditorComponent createEditorComponent(EditorInput input) {
        var providers = Editor.providers(input).toList();

        Exception exception = null;

        for (Editor.Provider provider : providers) {
            try {
                return new EditorComponent(provider.createEditor(input, sharedSite), ops);
            } catch (Exception e) {
                exception = e;
            }
        }

        throw new IllegalArgumentException("Unable to find a suitable editor for input: " + input, exception);
    }

    private <T> Optional<T> forEachEditor(
        EditorStackContainer container,
        Function<EditorHistory, Optional<T>> terminator
    ) {
        return forEachStack(container, stack -> forEachEditor(stack, terminator));
    }

    private <T> Optional<T> forEachEditor(EditorStack stack, Function<EditorHistory, Optional<T>> terminator) {
        for (int i = 0; i < stack.getTabCount(); i++) {
            var component = (EditorHistory) stack.getComponentAt(i);
            var result = terminator.apply(component);
            if (result.isPresent()) {
                return result;
            }
        }
        return Optional.empty();
    }

    private <T> Optional<T> forEachStack(
        EditorStackContainer container,
        Function<EditorStack, Optional<T>> terminator
    ) {
        if (container.isLeaf()) {
            return terminator.apply(container.getEditorStack());
        }

        var left = forEachStack(container.getLeftContainer(), terminator);
        if (left.isPresent()) {
            return left;
        }

        return forEachStack(container.getRightContainer(), terminator);
    }

    private EditorStackDropOverlay obtainOverlay() {
        var rootPane = root.getRootPane();

        if (overlay == null) {
            overlay = new EditorStackDropOverlay(this);
            rootPane.getLayeredPane().add(overlay, OVERLAY_LAYER);
        }

        Insets insets = rootPane.getInsets();
        Rectangle bounds = new Rectangle(
            SwingUtilities.convertPoint(root, -insets.left, -insets.top, rootPane),
            root.getSize()
        );
        overlay.setBounds(bounds);

        return overlay;
    }

    private class EditorDragSourceListener extends MouseAdapter {
        private final EditorStack stack;
        private int index;

        EditorDragSourceListener(EditorStack stack) {
            this.stack = stack;
        }

        @Override
        public void mousePressed(MouseEvent e) {
            if (SwingUtilities.isLeftMouseButton(e)) {
                index = stack.indexAtLocation(e.getX(), e.getY());
            }
        }

        @Override
        public void mouseDragged(MouseEvent e) {
            if (index < 0 || !SwingUtilities.isLeftMouseButton(e)) {
                return;
            }

            var overlay = obtainOverlay();
            overlay.setVisible(true);
            overlay.update(stack, e.getXOnScreen(), e.getYOnScreen());
        }

        @Override
        public void mouseReleased(MouseEvent e) {
            if (index < 0 || !SwingUtilities.isLeftMouseButton(e)) {
                return;
            }

            var overlay = obtainOverlay();
            overlay.setVisible(false);
            overlay.getTarget().ifPresent(result -> {
                switch (result) {
                    case EditorStackDropTarget.Move(var target, int targetIndex) ->
                        stack.move(stack.getEditorAt(index), target, targetIndex);
                    case EditorStackDropTarget.Split(var target, var targetPosition) ->
                        stack.move(stack.getEditorAt(index), target, targetPosition);
                }
            });
            overlay.release();
        }
    }
}
