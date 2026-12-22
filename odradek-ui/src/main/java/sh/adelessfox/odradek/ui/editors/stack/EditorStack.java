package sh.adelessfox.odradek.ui.editors.stack;

import com.formdev.flatlaf.extras.components.FlatTabbedPane;
import sh.adelessfox.odradek.ui.components.Splitter.Orientation;
import sh.adelessfox.odradek.ui.editors.Editor;
import sh.adelessfox.odradek.ui.editors.EditorInput;
import sh.adelessfox.odradek.ui.editors.EditorManager.Activation;

import javax.swing.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A holder for one or more editors grouped together.
 */
public final class EditorStack extends FlatTabbedPane {
    public enum Position {
        CENTER,
        TOP,
        BOTTOM,
        LEFT,
        RIGHT
    }

    private final EditorStackManager manager;
    private EditorHistory lastEditor;
    private boolean suppressActivation;

    EditorStack(EditorStackManager manager) {
        this.manager = manager;

        setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
        setHasFullBorder(true);
        setTabsClosable(true);
        setTabCloseToolTipText("Close");
        setTabCloseCallback((_, index) -> manager.closeEditor(getEditorAt(index)));
        setStyle("selectedBackground: @componentBackground");

        addChangeListener(_ -> {
            if (suppressActivation) {
                return;
            }
            var newEditor = (EditorHistory) getSelectedComponent();
            if (lastEditor == newEditor) {
                return;
            }

            // Deactivate last editor
            if (lastEditor != null) {
                lastEditor.deactivate();
            }

            // Retrieve new editor. If it doesn't exist, then this stack is empty; otherwise, activate
            lastEditor = newEditor;
            if (lastEditor == null) {
                getContainer().compact();
            } else {
                lastEditor.activate();
            }

            // Update the navigation toolbar. It might be hidden if there's just a single entry in the history
            setTrailingComponent(lastEditor == null ? null : lastEditor.getNavigationToolBar());
        });

        addMouseListener(new MouseAdapter() {
            private int lastPressedIndex;

            @Override
            public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isMiddleMouseButton(e)) {
                    lastPressedIndex = indexAtLocation(e.getX(), e.getY());
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isMiddleMouseButton(e) &&
                    lastPressedIndex >= 0 &&
                    lastPressedIndex == indexAtLocation(e.getX(), e.getY())
                ) {
                    manager.closeEditor(getEditorAt(lastPressedIndex));
                    lastPressedIndex = -1;
                }
            }
        });
    }

    @Override
    public String getUIClassID() {
        return "EditorStackUI";
    }

    void insertEditor(EditorInput input, EditorHistory component, Activation activation) {
        if (activation == Activation.NO && getTabCount() == 0) {
            // Swing automatically selects the first tab. Clear that selection without activating it
            suppressActivation = true;
            try {
                insertTab(input.getName(), null, component, input.getDescription(), 0);
                setSelectedIndex(-1);
            } finally {
                suppressActivation = false;
            }
        } else {
            int index = activation == Activation.NO ? getTabCount() : getSelectedIndex() + 1;
            insertTab(input.getName(), null, component, input.getDescription(), index);
        }
    }

    public boolean move(Editor sourceEditor, EditorStack targetStack) {
        for (int i = 0; i < getTabCount(); i++) {
            var editor = getEditorAt(i);
            if (editor == sourceEditor) {
                return move(this, i, targetStack, targetStack.getTabCount());
            }
        }
        return false;
    }

    public boolean move(Editor sourceEditor, EditorStack targetStack, Position position) {
        for (int i = 0; i < getTabCount(); i++) {
            var editor = getEditorAt(i);
            if (editor == sourceEditor) {
                return move(this, i, targetStack, position);
            }
        }
        return false;
    }

    public boolean move(Editor sourceEditor, EditorStack targetStack, int targetIndex) {
        for (int i = 0; i < getTabCount(); i++) {
            var editor = getEditorAt(i);
            if (editor == sourceEditor) {
                return move(this, i, targetStack, targetIndex);
            }
        }
        return false;
    }

    private static boolean move(EditorStack source, int sourceIndex, EditorStack target, Position targetPosition) {
        if (source == target && target.getTabCount() < 2) {
            return false;
        }

        EditorStack destination = switch (targetPosition) {
            case CENTER -> target;
            case TOP -> target.getContainer().split(Orientation.VERTICAL, 0.5, true).targetStack();
            case BOTTOM -> target.getContainer().split(Orientation.VERTICAL, 0.5, false).targetStack();
            case LEFT -> target.getContainer().split(Orientation.HORIZONTAL, 0.5, true).targetStack();
            case RIGHT -> target.getContainer().split(Orientation.HORIZONTAL, 0.5, false).targetStack();
        };

        return move(source, sourceIndex, destination, destination.getTabCount());
    }

    private static boolean move(EditorStack source, int sourceIndex, EditorStack target, int targetIndex) {
        Objects.checkIndex(sourceIndex, source.getTabCount());
        Objects.checkIndex(targetIndex, target.getTabCount() + 1);

        if (source == target && sourceIndex == targetIndex) {
            // No-op
            return false;
        }

        var title = source.getTitleAt(sourceIndex);
        var icon = source.getIconAt(sourceIndex);
        var tooltip = source.getToolTipTextAt(sourceIndex);
        var component = source.getComponentAt(sourceIndex);

        source.remove(sourceIndex);

        if (source != target) {
            // Between different stacks
            target.insertTab(title, icon, component, tooltip, targetIndex);
            target.setSelectedIndex(targetIndex);
        } else if (targetIndex == source.getTabCount()) {
            // Within the same stack, the last tab
            target.insertTab(title, icon, component, tooltip, target.getTabCount());
            target.setSelectedIndex(target.getTabCount() - 1);
        } else if (sourceIndex > targetIndex) {
            // Within the same stack, before the source tab
            target.insertTab(title, icon, component, tooltip, targetIndex);
            target.setSelectedIndex(targetIndex);
        } else {
            // Within the same stack, after the source tab
            target.insertTab(title, icon, component, tooltip, targetIndex - 1);
            target.setSelectedIndex(targetIndex - 1);
        }

        source.getContainer().compact();
        return true;
    }

    public EditorStackContainer getContainer() {
        return (EditorStackContainer) getParent();
    }

    public Optional<EditorStack> getOpposite() {
        EditorStackContainer container = getContainer();
        if (!container.isLeaf()) {
            return Optional.empty();
        }
        Optional<EditorStackContainer> opposite = container.getOpposite(container);
        return opposite
            .filter(EditorStackContainer::isLeaf)
            .map(EditorStackContainer::getEditorStack);
    }

    public List<Editor> getEditors() {
        return manager.getEditors(this);
    }

    public Optional<Editor> getSelectedEditor() {
        if (lastEditor != null) {
            return Optional.of(lastEditor.current().editor);
        }
        return Optional.empty();
    }

    public Editor getEditorAt(int index) {
        Objects.checkIndex(index, getTabCount());
        var component = (JComponent) getComponentAt(index);
        return manager.findEditor(component).orElseThrow();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        if (!(getParent() instanceof EditorStackContainer)) {
            throw new IllegalStateException("Illegal parent of an editor stack");
        }
    }

    @Override
    public void removeTabAt(int index) {
        boolean hadSelection = getSelectedIndex() >= 0;
        if (index > 0 && index == getSelectedIndex()) {
            // When closing the active tab, the default implementation removes that tab and
            // keeps the old selection index, effectively selecting the tab to the right.
            // This code selects the tab to the left instead because it seems more intuitive.
            setSelectedIndex(index - 1);
        }

        super.removeTabAt(index);
        if (!hadSelection && getTabCount() == 0) {
            // There is no selection change to trigger compaction.
            getContainer().compact();
        }
    }
}
