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
import sh.adelessfox.odradek.serialization.*;
import sh.adelessfox.odradek.ui.Focusable;
import sh.adelessfox.odradek.ui.Viewer;
import sh.adelessfox.odradek.ui.actions.Actions;
import sh.adelessfox.odradek.ui.data.DataKeys;
import sh.adelessfox.odradek.ui.editors.Editor;
import sh.adelessfox.odradek.ui.editors.EditorInput;
import sh.adelessfox.odradek.ui.editors.EditorSite;
import sh.adelessfox.odradek.ui.util.Icons;

import javax.swing.*;
import java.util.*;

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

    public record State(
        Optional<String> selection,
        Map<String, CodecPayload<?>> viewers
    ) {
        static final Codec<State> CODEC = RecordCodecBuilder.<State>of()
            .field("selection", State::selection, Codecs.optional(Codecs.STRING))
            .field("viewers", State::viewers, Codecs.mapOf(Codecs.PASSTHROUGH))
            .build(State::new);

        public State {
            viewers = Map.copyOf(viewers);
        }
    }

    private record ViewerTab(String id, Viewer viewer) {
    }

    private final ObjectEditorInput input;
    private final DataContext dataContext;
    private final List<ViewerTab> viewers = new ArrayList<>();

    private FlatTabbedPane pane;
    private ViewerTab selectedViewer;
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
        if (selectedViewer != null && selectedViewer.viewer() instanceof Focusable focusable) {
            return focusable.isFocused();
        } else {
            return pane != null && pane.getSelectedComponent() instanceof JComponent component && component.isFocusOwner();
        }
    }

    @Override
    public void setFocus() {
        if (selectedViewer != null && selectedViewer.viewer() instanceof Focusable focusable) {
            focusable.setFocus();
        } else if (pane != null && pane.getSelectedComponent() instanceof JComponent component) {
            component.requestFocusInWindow();
        }
    }

    @Override
    public void activate() {
        if (!active) {
            active = true;
            if (selectedViewer != null) {
                selectedViewer.viewer().activate();
            }
        }
    }

    @Override
    public void deactivate() {
        if (active) {
            active = false;
            if (selectedViewer != null) {
                selectedViewer.viewer().deactivate();
            }
        }
    }

    @Override
    public void dispose() {
        deactivate();
        for (var tab : viewers) {
            tab.viewer().dispose();
        }
    }

    // region State
    @Override
    public Codec<State> stateCodec() {
        return State.CODEC;
    }

    @Override
    public State saveState(CodecOps<?> ops) {
        var selection = Optional.ofNullable(this.selectedViewer).map(ViewerTab::id);
        var states = new HashMap<String, CodecPayload<?>>();
        for (ViewerTab viewer : viewers) {
            if (viewer.viewer() instanceof Stateful<?> stateful) {
                states.put(viewer.id(), stateful.savePayload(ops));
            }
        }
        return new State(selection, states);
    }

    @Override
    public void restoreState(State state) {
        var selection = state.selection.orElse(null);
        for (int i = 0; i < viewers.size(); i++) {
            var viewer = viewers.get(i);
            if (viewer.id().equals(selection)) {
                pane.setSelectedIndex(i);
            }
            if (viewer.viewer() instanceof Stateful<?> stateful) {
                var payload = state.viewers().get(viewer.id());
                if (payload != null) {
                    stateful.restorePayload(payload);
                }
            }
        }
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
            int index = pane.getSelectedIndex();
            var tab = index < 0 ? null : viewers.get(index);
            if (selectedViewer == tab) {
                return;
            }
            if (active && selectedViewer != null) {
                selectedViewer.viewer().deactivate();
            }
            selectedViewer = tab;
            if (active && selectedViewer != null) {
                selectedViewer.viewer().activate();
            }
        });

        Converter.converters(object.getType()).forEach(converter -> {
            Viewer.providers(converter.outputType()).forEach(provider -> {
                var result = converter.convert(object, game);
                if (result.isEmpty()) {
                    return;
                }

                var viewer = provider.create(result.get(), game, selection, dataContext);

                viewers.add(new ViewerTab(provider.id(), viewer));
                pane.insertTab(
                    provider.name(),
                    provider.icon().flatMap(Icons::getIconFromUri).orElse(null),
                    viewer.createComponent(),
                    null,
                    pane.getTabCount()
                );
            });
        });

        if (pane.getTabCount() > 0) {
            pane.setSelectedIndex(0);
        }

        return pane;
    }
}
