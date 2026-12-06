package sh.adelessfox.odradek.ui.editors.stack;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sh.adelessfox.odradek.serialization.CodecOps;
import sh.adelessfox.odradek.serialization.CodecPayload;
import sh.adelessfox.odradek.serialization.Stateful;
import sh.adelessfox.odradek.ui.editors.Editor;
import sh.adelessfox.odradek.ui.editors.EditorManager;

import javax.swing.*;
import java.awt.*;
import java.util.Optional;

final class EditorComponent extends JComponent {
    private static final Logger log = LoggerFactory.getLogger(EditorComponent.class);

    final Editor editor;
    final Editor.Provider provider;
    final CodecOps<?> ops;

    Optional<CodecPayload<?>> pendingState = Optional.empty();

    public EditorComponent(Editor editor, Editor.Provider provider, CodecOps<?> ops) {
        this.editor = editor;
        this.provider = provider;
        this.ops = ops;
        setLayout(new BorderLayout());
    }

    void initialize() {
        if (!hasComponent()) {
            setComponent(editor.createComponent());
            if (editor instanceof Stateful<?> stateful) {
                var state = pendingState;
                pendingState = Optional.empty();
                state.ifPresent(payload -> {
                    try {
                        restoreState(stateful, payload);
                    } catch (Exception e) {
                        log.warn("Unable to restore state for editor {}", editor.getClass().getName(), e);
                    }
                });
            }
        }
    }

    EditorManager.HistoryEntry snapshot() {
        var state = pendingState;
        if (hasComponent() && editor instanceof Stateful<?> stateful) {
            try {
                state = Optional.of(saveState(stateful, ops));
            } catch (RuntimeException e) {
                log.warn("Unable to save state for editor {}", editor.getClass().getName(), e);
            }
        }
        return new EditorManager.HistoryEntry(editor.getInput(), state);
    }

    private static <T, V> CodecPayload<V> saveState(Stateful<T> stateful, CodecOps<V> ops) {
        T state = stateful.saveState();
        V encoded = stateful.stateCodec().encode(state, ops);
        return ops.wrap(encoded);
    }

    private static <T> void restoreState(Stateful<T> stateful, CodecPayload<?> payload) {
        stateful.restoreState(payload.decode(stateful.stateCodec()));
    }

    boolean hasComponent() {
        BorderLayout layout = (BorderLayout) getLayout();
        return layout.getLayoutComponent(BorderLayout.CENTER) != null;
    }

    void setComponent(JComponent component) {
        setComponent(component, BorderLayout.CENTER);
    }

    private void setComponent(JComponent component, Object constraint) {
        var layout = (BorderLayout) getLayout();
        var currentComponent = layout.getLayoutComponent(constraint);
        boolean needsValidation = false;

        if (currentComponent != null) {
            remove(currentComponent);
            needsValidation = true;
        }

        if (component != null) {
            add(component, constraint);
            needsValidation = true;
        }

        if (needsValidation) {
            validate();
        }
    }
}
