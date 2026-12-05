package sh.adelessfox.odradek.app.ui.editors;

import com.formdev.flatlaf.extras.components.FlatTabbedPane;
import sh.adelessfox.odradek.app.ui.tools.bookmarks.data.BookmarkKey;
import sh.adelessfox.odradek.app.ui.tools.bookmarks.data.Bookmarkable;
import sh.adelessfox.odradek.data.DataContext;
import sh.adelessfox.odradek.data.DataContextOwner;
import sh.adelessfox.odradek.game.Converter;
import sh.adelessfox.odradek.game.Game;
import sh.adelessfox.odradek.game.ObjectHolder;
import sh.adelessfox.odradek.game.decima.ObjectId;
import sh.adelessfox.odradek.game.decima.ObjectTypeHolder;
import sh.adelessfox.odradek.rtti.ClassTypeInfo;
import sh.adelessfox.odradek.rtti.data.TypedObject;
import sh.adelessfox.odradek.rtti.util.TypePath;
import sh.adelessfox.odradek.serialization.Codec;
import sh.adelessfox.odradek.serialization.CodecOps;
import sh.adelessfox.odradek.serialization.Stateful;
import sh.adelessfox.odradek.ui.Focusable;
import sh.adelessfox.odradek.ui.Viewer;
import sh.adelessfox.odradek.ui.actions.Actions;
import sh.adelessfox.odradek.ui.data.DataKeys;
import sh.adelessfox.odradek.ui.editors.Editor;
import sh.adelessfox.odradek.ui.editors.EditorInput;
import sh.adelessfox.odradek.ui.editors.EditorSite;
import sh.adelessfox.odradek.ui.util.Icons;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ObjectEditor
    implements Editor, Stateful<ObjectEditor.State>, ObjectTypeHolder, ObjectHolder<TypedObject>, Bookmarkable, DataContextOwner {

    public static final class Provider implements Editor.Provider {
        @Override
        public Editor createEditor(EditorInput input, EditorSite site) {
            return new ObjectEditor((ObjectEditorInput) input, site);
        }

        @Override
        public Match matches(EditorInput input) {
            return input instanceof ObjectEditorInput ? Match.PRIMARY : Match.NONE;
        }
    }

    public record State(int selectedViewer) {
        static final Codec<State> CODEC = new Codec<>() {
            @Override
            public <V> V encode(State input, CodecOps<V> ops) {
                var map = Map.of("selectedViewer", ops.create(input.selectedViewer()));
                return ops.createMap(map);
            }

            @Override
            public <V> State decode(V input, CodecOps<V> ops) {
                var map = ops.getMap(input);
                var selectedViewer = map.containsKey("selectedViewer") ? ops.getNumber(map.get("selectedViewer")) : 0;
                return new State(selectedViewer.intValue());
            }
        };
    }

    private final ObjectEditorInput input;
    private final DataContext dataContext;
    private final List<Viewer> viewers = new ArrayList<>();

    private FlatTabbedPane pane;
    private Viewer lastViewer;
    private boolean active;

    private ObjectEditor(ObjectEditorInput input, EditorSite site) {
        this.input = input;
        dataContext = new DataContext(site.getDataContext());
        dataContext.put(DataKeys.GAME, input.game());
        dataContext.put(DataKeys.SELECTION_LIST, List.of(this));
    }

    @Override
    public JComponent createComponent() {
        if (pane == null) {
            pane = createRoot(input.game(), input.object(), input.selection());
        }
        return pane;
    }

    @Override
    public EditorInput getInput() {
        return input;
    }

    @Override
    public boolean isFocused() {
        if (lastViewer instanceof Focusable focusable) {
            return focusable.isFocused();
        } else {
            return pane.getSelectedComponent().isFocusOwner();
        }
    }

    @Override
    public void setFocus() {
        if (lastViewer instanceof Focusable focusable) {
            focusable.setFocus();
        } else {
            pane.getSelectedComponent().requestFocusInWindow();
        }
    }

    @Override
    public void activate() {
        if (!active && lastViewer != null) {
            active = true;
            lastViewer.activate();
        }
    }

    @Override
    public void deactivate() {
        if (active) {
            active = false;
            lastViewer.deactivate();
        }
    }

    @Override
    public void dispose() {
        deactivate();
        for (Viewer viewer : viewers) {
            viewer.dispose();
        }
    }

    // region State
    @Override
    public Codec<State> stateCodec() {
        return State.CODEC;
    }

    @Override
    public State saveState() {
        int selectedViewer = viewers.indexOf(lastViewer);
        return new State(selectedViewer);
    }

    @Override
    public void restoreState(State state) {
        pane.setSelectedIndex(state.selectedViewer());
    }
    // endregion

    @Override
    public ObjectId objectId() {
        return input.objectId();
    }

    @Override
    public ClassTypeInfo objectType() {
        return input.object().getType();
    }

    @Override
    public TypedObject object() {
        return input.object();
    }

    @Override
    public BookmarkKey bookmarkKey() {
        return new BookmarkKey.OfObject(input.objectId());
    }

    @Override
    public DataContext getDataContext() {
        return dataContext;
    }

    private FlatTabbedPane createRoot(Game game, TypedObject object, Optional<TypePath> selection) {
        var pane = new FlatTabbedPane();
        pane.setTabPlacement(SwingConstants.BOTTOM);
        pane.setTabLayoutPolicy(JTabbedPane.SCROLL_TAB_LAYOUT);
        pane.setLeadingComponent(Actions.createToolBar(ObjectEditorMenu.TOOLBAR_ID, dataContext));
        pane.setStyle("selectedBackground: @componentBackground");
        pane.addChangeListener(_ -> {
            if (active && lastViewer != null) {
                lastViewer.deactivate();
            }
            lastViewer = viewers.get(pane.getSelectedIndex());
            if (active) {
                lastViewer.activate();
            }
        });

        Converter.converters(object.getType()).forEach(converter -> {
            Viewer.providers(converter.outputType()).forEach(provider -> {
                var result = converter.convert(object, game);
                if (result.isEmpty()) {
                    return;
                }

                var viewer = provider.create(result.get(), game, selection, dataContext);

                viewers.add(viewer);
                pane.insertTab(
                    provider.name(),
                    provider.icon().flatMap(Icons::getIconFromUri).orElse(null),
                    viewer.createComponent(),
                    null,
                    pane.getTabCount()
                );
            });
        });

        pane.setSelectedIndex(0);

        return pane;
    }
}
