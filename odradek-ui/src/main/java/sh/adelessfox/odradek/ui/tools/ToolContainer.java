package sh.adelessfox.odradek.ui.tools;

import com.formdev.flatlaf.FlatClientProperties;
import com.formdev.flatlaf.ui.FlatLineBorder;
import com.formdev.flatlaf.util.UIScale;
import net.miginfocom.swing.MigLayout;
import sh.adelessfox.odradek.data.DataContext;
import sh.adelessfox.odradek.ui.Focusable;
import sh.adelessfox.odradek.ui.components.FrameBackgroundPainter;
import sh.adelessfox.odradek.ui.util.Fugue;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.*;
import java.util.List;
import java.util.function.Predicate;

public final class ToolContainer extends JComponent implements ToolManager, PropertyChangeListener {
    private final DataContext dataContext;
    private final Map<String, ToolPanelState> panelById = new HashMap<>();
    private final Map<ToolPanel.Placement, List<ToolPanelState>> groupByPlacement = new HashMap<>();

    private final SplitterContainer container;
    private final ToolButtonPanel leftButtons;
    private final ToolButtonPanel rightButtons;

    private boolean showToolNames;

    public ToolContainer() {
        this(new DataContext());
    }

    public ToolContainer(DataContext dataContext) {
        this.dataContext = Objects.requireNonNull(dataContext, "dataContext");
        container = new SplitterContainer();
        leftButtons = new ToolButtonPanel();
        rightButtons = new ToolButtonPanel();

        setLayout(new BorderLayout());
        add(container, BorderLayout.CENTER);
        add(leftButtons, BorderLayout.WEST);
        add(rightButtons, BorderLayout.EAST);

        updateButtons();
        ToolButtonRepainter.install();
    }

    @Override
    public JComponent getComponent() {
        return this;
    }

    @Override
    public void setCenter(JComponent component) {
        container.setCenter(component);
    }

    @Override
    public void addPanel(ToolPanel.Provider provider) {
        var state = new ToolPanelState(provider, provider.placement());
        if (panelById.putIfAbsent(provider.id(), state) != null) {
            throw new IllegalArgumentException("Tool panel with ID '" + provider.id() + "' is already registered");
        }
        getGroupFor(provider.placement()).add(state);
        updateButtons();
    }

    @Override
    public void openPanel(String id, boolean focus) {
        var state = findPanel(id).orElse(null);
        if (state == null || state.open) {
            return;
        }

        var group = getGroupFor(state.placement);
        for (ToolPanelState other : group) {
            closePanel(other.provider.id());
        }

        if (state.panel == null) {
            state.panel = state.provider.create(state);
        }

        openPanel(state, focus);

        leftButtons.repaint();
        rightButtons.repaint();
    }

    @Override
    public void closePanel(String id) {
        var state = findPanel(id).orElse(null);
        if (state == null || !state.open) {
            return;
        }

        container.setComponent(null, state.placement);
        state.open = false;

        leftButtons.repaint();
        rightButtons.repaint();
    }

    @Override
    public void movePanel(String id, ToolPanel.Placement placement, int index) {
        var state = findPanel(id).orElse(null);
        if (state == null || state.placement.equals(placement)) {
            return;
        }

        if (state.open) {
            var group = getGroupFor(placement);
            for (ToolPanelState other : group) {
                if (other != state) {
                    closePanel(other.provider.id());
                }
            }

            container.setComponent(null, state.placement);
        }

        var moved = state.movedTo(placement);
        panelById.put(id, moved);
        getGroupFor(state.placement).remove(state);
        getGroupFor(placement).add(index, moved);

        if (moved.open) {
            openPanel(moved, false);
        }

        updateButtons();
    }

    @Override
    public Optional<String> findPanelId(Component component) {
        for (ToolPanelState state : panelById.values()) {
            if (state.open && SwingUtilities.isDescendingFrom(component, state.component)) {
                return Optional.of(state.provider.id());
            }
        }
        return Optional.empty();
    }

    @Override
    public void focusPanel(String id) {
        var state = panelById.get(id);
        if (state != null && state.open) {
            if (state.panel instanceof Focusable focusable) {
                focusable.setFocus();
            } else {
                state.component.requestFocusInWindow();
            }
        }
    }

    @Override
    public ToolState getState() {
        return new ToolState(
            getState(ToolPanel.Placement.Anchor.LEFT),
            getState(ToolPanel.Placement.Anchor.RIGHT),
            getState(ToolPanel.Placement.Anchor.BOTTOM),
            showToolNames
        );
    }

    @Override
    public void setState(ToolState state) {
        setState(ToolPanel.Placement.Anchor.LEFT, state.left());
        setState(ToolPanel.Placement.Anchor.RIGHT, state.right());
        setState(ToolPanel.Placement.Anchor.BOTTOM, state.bottom());
        setToolNamesVisible(state.showToolNames());
    }

    @Override
    public void setWeight(ToolPanel.Placement.Anchor anchor, double weight) {
        var oldWeights = container.getWeights(anchor);
        var newWeights = new ToolState.Anchor.Weights(oldWeights.inner(), weight);
        container.setWeights(anchor, newWeights);
    }

    @Override
    public void setToolNamesVisible(boolean visible) {
        if (showToolNames != visible) {
            showToolNames = visible;
            updateButtons();
        }
    }

    @Override
    public void addNotify() {
        super.addNotify();

        UIManager.addPropertyChangeListener(this);
        UIManager.getDefaults().addPropertyChangeListener(this);

        updatePanelsTreeUI();
    }

    @Override
    public void removeNotify() {
        super.removeNotify();

        UIManager.removePropertyChangeListener(this);
        UIManager.getDefaults().removePropertyChangeListener(this);
    }

    @Override
    public void propertyChange(PropertyChangeEvent event) {
        if (!"lookAndFeel".equals(event.getPropertyName())) {
            return;
        }
        updatePanelsTreeUI();
    }

    private void updatePanelsTreeUI() {
        for (ToolPanelState state : panelById.values()) {
            // Unless a better way to toggle visibility of individual components
            // is found without altering the hierarchy, use this to aid in
            // updating the LaF in case the theme is changed while either
            // component is hidden.

            if (state.component != null) {
                SwingUtilities.updateComponentTreeUI(state.component);
            }
        }
    }

    private ToolState.Anchor getState(ToolPanel.Placement.Anchor anchor) {
        var primary = getState(new ToolPanel.Placement(anchor, true));
        var secondary = getState(new ToolPanel.Placement(anchor, false));
        var weights = container.getWeights(anchor);
        return new ToolState.Anchor(primary, secondary, weights);
    }

    private ToolState.Anchor.Group getState(ToolPanel.Placement placement) {
        var ids = new ArrayList<String>();
        var selection = OptionalInt.empty();

        var group = getGroupFor(placement);
        for (ToolPanelState pane : group) {
            if (pane.open) {
                selection = OptionalInt.of(ids.size());
            }
            ids.add(pane.provider.id());
        }

        return new ToolState.Anchor.Group(ids, selection);
    }

    private void setState(ToolPanel.Placement.Anchor anchor, ToolState.Anchor state) {
        setState(new ToolPanel.Placement(anchor, true), state.primary());
        setState(new ToolPanel.Placement(anchor, false), state.secondary());
        container.setWeights(anchor, state.weights());
    }

    private void setState(ToolPanel.Placement placement, ToolState.Anchor.Group state) {
        for (int i = 0; i < state.tools().size(); i++) {
            movePanel(state.tools().get(i), placement, i);
        }
        for (ToolPanelState pane : getGroupFor(placement)) {
            var selection = state.selection();
            if (selection.isPresent() && pane.provider.id().equals(state.tools().get(selection.getAsInt()))) {
                openPanel(pane.provider.id(), false);
            } else {
                closePanel(pane.provider.id());
            }
        }
    }

    private void togglePanel(ToolPanel.Provider provider) {
        togglePanel(provider.id());
    }

    private void togglePanel(String id) {
        ToolPanelState state = findPanel(id).orElse(null);
        if (state == null) {
            return;
        }
        if (state.open) {
            closePanel(id);
        } else {
            openPanel(id, true);
        }
    }

    private void openPanel(ToolPanelState state, boolean focus) {
        var component = state.getOrCreateComponent();
        container.setComponent(component, state.placement);
        state.open = true;

        if (focus) {
            component.requestFocusInWindow();
        }
    }

    private Optional<ToolPanelState> findPanel(String id) {
        return Optional.ofNullable(panelById.get(id));
    }

    private void updateButtons() {
        var style = showToolNames ? ToolButton.Style.ICON_WITH_TEXT : ToolButton.Style.ICON;

        var leftPrimary = getGroupFor(ToolPanel.Placement.Anchor.LEFT, true);
        var leftSecondary = getGroupFor(ToolPanel.Placement.Anchor.LEFT, false);
        var leftBottom = getGroupFor(ToolPanel.Placement.Anchor.BOTTOM, true);
        rebuildButtons(leftButtons, leftPrimary, leftSecondary, leftBottom, ToolButton.Placement.LEFT, style);

        var rightPrimary = getGroupFor(ToolPanel.Placement.Anchor.RIGHT, true);
        var rightSecondary = getGroupFor(ToolPanel.Placement.Anchor.RIGHT, false);
        var rightBottom = getGroupFor(ToolPanel.Placement.Anchor.BOTTOM, false);
        rebuildButtons(rightButtons, rightPrimary, rightSecondary, rightBottom, ToolButton.Placement.RIGHT, style);
    }

    private List<ToolPanelState> getGroupFor(ToolPanel.Placement.Anchor anchor, boolean primary) {
        return getGroupFor(new ToolPanel.Placement(anchor, primary));
    }

    private List<ToolPanelState> getGroupFor(ToolPanel.Placement placement) {
        return groupByPlacement.computeIfAbsent(placement, _ -> new ArrayList<>());
    }

    private void rebuildButtons(
        ToolButtonPanel strip,
        List<ToolPanelState> primary,
        List<ToolPanelState> secondary,
        List<ToolPanelState> bottom,
        ToolButton.Placement placement,
        ToolButton.Style style
    ) {
        strip.removeAll();
        for (ToolPanelState state : primary) {
            strip.add(createButton(state, placement, style));
        }
        if (!primary.isEmpty() && !secondary.isEmpty()) {
            strip.add(new JSeparator(), "al center,w 16");
        }
        for (ToolPanelState state : secondary) {
            strip.add(createButton(state, placement, style));
        }
        if (!bottom.isEmpty()) {
            strip.add(Box.createVerticalGlue(), "pushy,growy");
        }
        for (ToolPanelState state : bottom) {
            strip.add(createButton(state, placement, style));
        }
        strip.setVisible(strip.getComponentCount() > 0);
        strip.revalidate();
        strip.repaint();
    }

    private ToolButton createButton(
        ToolPanelState state,
        ToolButton.Placement placement,
        ToolButton.Style style
    ) {
        var button = new ToolButton(
            state.provider,
            this::isPanelSelected,
            this::isPanelFocused,
            this::togglePanel,
            placement,
            style);
        button.setComponentPopupMenu(createButtonPopupMenu(state));
        return button;
    }

    private JPopupMenu createButtonPopupMenu(ToolPanelState state) {
        var moveTo = new JMenu("Move to");

        var placements = List.of(
            new ToolPanel.Placement(ToolPanel.Placement.Anchor.LEFT, true),
            new ToolPanel.Placement(ToolPanel.Placement.Anchor.LEFT, false),
            new ToolPanel.Placement(ToolPanel.Placement.Anchor.BOTTOM, true),
            new ToolPanel.Placement(ToolPanel.Placement.Anchor.BOTTOM, false),
            new ToolPanel.Placement(ToolPanel.Placement.Anchor.RIGHT, false),
            new ToolPanel.Placement(ToolPanel.Placement.Anchor.RIGHT, true));

        for (ToolPanel.Placement placement : placements) {
            var action = new AbstractAction(getLabelForPlacement(placement)) {
                @Override
                public void actionPerformed(ActionEvent e) {
                    movePanel(state.provider.id(), placement, 0);
                }
            };
            action.putValue(Action.SMALL_ICON, getIconForPlacement(placement));
            action.setEnabled(!placement.equals(state.placement));
            moveTo.add(action);
        }

        var showText = new JCheckBoxMenuItem("Show tool names", showToolNames);
        showText.addActionListener(_ -> {
            showToolNames = showText.isSelected();
            updateButtons();
        });

        var menu = new JPopupMenu();
        menu.add(moveTo);
        menu.addSeparator();
        menu.add(showText);

        return menu;
    }

    private static String getLabelForPlacement(ToolPanel.Placement placement) {
        return switch (placement.anchor()) {
            case LEFT -> placement.primary() ? "Left Top" : "Left Bottom";
            case RIGHT -> placement.primary() ? "Right Top" : "Right Bottom";
            case BOTTOM -> placement.primary() ? "Bottom Left" : "Bottom Right";
        };
    }

    private static Icon getIconForPlacement(ToolPanel.Placement placement) {
        return switch (placement.anchor()) {
            case LEFT -> Fugue.getIcon("application-dock-180");
            case RIGHT -> Fugue.getIcon("application-dock");
            case BOTTOM -> Fugue.getIcon("application-dock-270");
        };
    }

    private boolean isPanelSelected(ToolPanel.Provider provider) {
        return findPanel(provider.id()).filter(x -> x.open).isPresent();
    }

    private boolean isPanelFocused(ToolPanel.Provider provider) {
        var panel = findPanel(provider.id()).orElse(null);
        if (panel == null) {
            return false;
        }
        var component = panel.component;
        if (component == null) {
            return false;
        }
        var focusManager = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        var focusOwner = focusManager.getPermanentFocusOwner();
        return focusOwner != null
            && SwingUtilities.isDescendingFrom(focusOwner, component)
            && isInActiveWindow(focusOwner, focusManager.getActiveWindow());
    }

    // com.formdev.flatlaf.ui.FlatUIUtils.isInActiveWindow
    static boolean isInActiveWindow(Component c, Window activeWindow) {
        var window = SwingUtilities.windowForComponent(c);
        return window == activeWindow
            || window != null && window.getType() == Window.Type.POPUP && window.getOwner() == activeWindow;
    }

    private final class ToolPanelState implements ToolSite {
        private final ToolPanel.Provider provider;
        private final ToolPanel.Placement placement;
        private ToolPanel panel;
        private JComponent component;
        private ToolPanelHeader header;
        private boolean open;

        private JComponent leadingComponent;
        private JComponent trailingComponent;

        ToolPanelState(ToolPanel.Provider provider, ToolPanel.Placement placement) {
            this.provider = provider;
            this.placement = placement;
        }

        @Override
        public DataContext getDataContext() {
            return dataContext;
        }

        private JComponent getOrCreateComponent() {
            if (component == null) {
                var label = new JLabel(provider.name());
                label.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 0));
                label.putClientProperty(FlatClientProperties.STYLE_CLASS, "semibold");

                header = new ToolPanelHeader();
                header.setLeadingComponent(label);

                var handler = new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        // TODO expand the panel on a left-button double-click
                        if (SwingUtilities.isMiddleMouseButton(e)) {
                            closePanel(provider.id());
                        }
                    }
                };

                header.addMouseListener(handler);
                label.addMouseListener(handler);

                component = new JPanel(new BorderLayout()) {
                    @Override
                    protected void paintComponent(Graphics graphics) {
                        if (!paintToolPanelBackground(graphics, this)) {
                            super.paintComponent(graphics);
                        }
                    }

                    @Override
                    public void updateUI() {
                        super.updateUI();
                        setBorder(new ToolPanelBorder(provider, ToolContainer.this::isPanelFocused));
                        setBackground(UIManager.getColor("ToolPanel.background"));
                    }
                };
                component.add(header, BorderLayout.NORTH);
                component.add(panel.createComponent());

                if (leadingComponent != null) {
                    header.setLeadingComponent(leadingComponent);
                    leadingComponent = null;
                }

                if (trailingComponent != null) {
                    header.setTrailingComponent(trailingComponent);
                    trailingComponent = null;
                }
            }

            return component;
        }

        @Override
        public void setLeadingComponent(JComponent component) {
            if (header == null) {
                leadingComponent = component;
            } else {
                header.setLeadingComponent(component);
            }
        }

        @Override
        public void setTrailingComponent(JComponent component) {
            if (header == null) {
                trailingComponent = component;
            } else {
                header.setTrailingComponent(component);
            }
        }

        private ToolPanelState movedTo(ToolPanel.Placement placement) {
            var moved = new ToolPanelState(provider, placement);
            moved.panel = panel;
            moved.component = component;
            moved.header = header;
            moved.open = open;
            moved.leadingComponent = leadingComponent;
            moved.trailingComponent = trailingComponent;
            return moved;
        }
    }

    private static boolean paintToolPanelBackground(Graphics graphics, JComponent component) {
        if (!FrameBackgroundPainter.paint(graphics, component)) {
            return false;
        }
        var tint = UIManager.getColor("ToolPanel.backgroundTint");
        if (tint != null) {
            var g = (Graphics2D) graphics.create();
            try {
                g.setColor(tint);
                g.fillRect(0, 0, component.getWidth(), component.getHeight());
            } finally {
                g.dispose();
            }
        }
        return true;
    }

    private static final class ToolPanelBorder extends FlatLineBorder {
        private final ToolPanel.Provider provider;
        private final Predicate<ToolPanel.Provider> focused;

        private final Color focusedColor;
        private final Color focus;

        public ToolPanelBorder(
            ToolPanel.Provider provider,
            Predicate<ToolPanel.Provider> focused
        ) {
            super(new Insets(1, 1, 1, 1), 0);
            this.provider = provider;
            this.focused = focused;

            this.focusedColor = UIManager.getColor("ToolPanel.focusedBorderColor");
            this.focus = UIManager.getColor("ToolPanel.borderColor");
        }

        @Override
        public Color getLineColor() {
            return focused.test(provider) ? focusedColor : focus;
        }

        @Override
        public float getLineThickness() {
            return 1;
        }
    }

    private static final class ToolPanelHeader extends JPanel {
        private int height;

        private JComponent leadingComponent;
        private JComponent trailingComponent;

        public ToolPanelHeader() {
            setOpaque(false);
            setLayout(new MigLayout("ins 0,fill,hidemode 3", "", "[grow,fill]"));
            updateUI();
        }

        void setLeadingComponent(JComponent component) {
            if (leadingComponent != null) {
                remove(leadingComponent);
            }
            leadingComponent = component;
            if (component != null) {
                add(component, "cell 0 0,pushx,growx");
            }
        }

        void setTrailingComponent(JComponent component) {
            if (trailingComponent != null) {
                remove(trailingComponent);
            }
            trailingComponent = component;
            if (component != null) {
                add(component, "cell 1 0");
            }
        }

        @Override
        public void updateUI() {
            super.updateUI();
            height = UIManager.getInt("ToolPanel.header.height");
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(0, UIScale.scale(height));
        }
    }

    private static final class ToolButtonPanel extends JPanel {
        ToolButtonPanel() {
            setOpaque(false);
            setLayout(new MigLayout("ins 0 4 0 4,gap 4,flowy"));
        }
    }

    // com.formdev.flatlaf.ui.FlatTabbedPaneUI.FlatSelectedTabRepainter
    private static final class ToolButtonRepainter implements PropertyChangeListener {
        private static ToolButtonRepainter instance;
        private final KeyboardFocusManager keyboardFocusManager;

        static synchronized void install() {
            if (instance != null) {
                return;
            }
            instance = new ToolButtonRepainter();
        }

        ToolButtonRepainter() {
            keyboardFocusManager = KeyboardFocusManager.getCurrentKeyboardFocusManager();
            keyboardFocusManager.addPropertyChangeListener(this);
        }

        @Override
        public void propertyChange(PropertyChangeEvent e) {
            switch (e.getPropertyName()) {
                case "permanentFocusOwner" -> {
                    Object oldValue = e.getOldValue();
                    Object newValue = e.getNewValue();
                    if (oldValue instanceof Component component) {
                        repaintSelectedPaneButtons(component);
                    }
                    if (newValue instanceof Component component) {
                        repaintSelectedPaneButtons(component);
                    }
                }
                case "activeWindow" -> {
                    Component permanentFocusOwner = keyboardFocusManager.getPermanentFocusOwner();
                    if (permanentFocusOwner != null) {
                        repaintSelectedPaneButtons(permanentFocusOwner);
                    }
                }
            }
        }

        private static void repaintSelectedPaneButtons(Component c) {
            if (c instanceof ToolContainer panel) {
                panel.repaint();
            }
            for (Component c2 = c; (c2 = SwingUtilities.getAncestorOfClass(ToolContainer.class, c2)) != null; ) {
                c2.repaint();
            }
        }
    }
}
