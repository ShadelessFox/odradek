package sh.adelessfox.odradek.app.ui;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.extras.FlatSVGUtils;
import sh.adelessfox.odradek.app.ui.component.main.MainEvent;
import sh.adelessfox.odradek.app.ui.menu.main.MainMenu;
import sh.adelessfox.odradek.app.ui.settings.ApplicationSettings;
import sh.adelessfox.odradek.app.ui.settings.ApplicationSettings.FocusTarget;
import sh.adelessfox.odradek.data.DataContext;
import sh.adelessfox.odradek.event.EventBus;
import sh.adelessfox.odradek.game.decima.ObjectIdHolder;
import sh.adelessfox.odradek.settings.Settings;
import sh.adelessfox.odradek.settings.SettingsEvent;
import sh.adelessfox.odradek.ui.actions.Actions;
import sh.adelessfox.odradek.ui.components.FrameBackgroundPainter;
import sh.adelessfox.odradek.ui.data.DataContexts;
import sh.adelessfox.odradek.ui.data.DataKeys;
import sh.adelessfox.odradek.ui.editors.Editor;
import sh.adelessfox.odradek.ui.editors.EditorManager;
import sh.adelessfox.odradek.ui.tools.ToolManager;

import javax.swing.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Optional;

final class MainWindow {
    private final JFrame frame = new JFrame();
    private final Settings settings;

    MainWindow(
        ApplicationParameters params,
        JComponent content,
        DataContext context,
        EditorManager editors,
        ToolManager tools
    ) {
        settings = context.require(ApplicationDataKeys.SETTINGS);

        frame.setContentPane(content);
        frame.setTitle("Odradek - " + params.sourcePath());
        frame.setIconImages(FlatSVGUtils.createWindowIconImages(MainWindow.class.getResource("application.svg")));
        frame.setSize(1280, 720);
        frame.setLocationRelativeTo(null);
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        var rootPane = frame.getRootPane();
        DataContexts.putDataContext(rootPane, context);
        Actions.installMenuBar(rootPane, MainMenu.ID, DataContexts.focusedComponent(context));
        FrameBackgroundPainter.setEnabled(rootPane, settings.get(ApplicationSettings.GRADIENT_BACKGROUND).value());

        bindEvents(context.require(DataKeys.EVENT_BUS), editors, tools);
    }

    void onClosing(Runnable capture) {
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                capture.run();
            }
        });
    }

    void onOpened(Runnable action) {
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                action.run();
            }
        });
    }

    void show() {
        JOptionPane.setRootFrame(frame);
        frame.setVisible(true);
    }

    static void setTheme(ApplicationSettings.Theme theme) {
        FlatLaf.setup(theme.createLookAndFeel());
        FlatLaf.updateUI();
    }

    private void bindEvents(EventBus events, EditorManager editors, ToolManager tools) {
        events.subscribe(MainEvent.SetGradientBackground.class, event ->
            FrameBackgroundPainter.setEnabled(frame.getRootPane(), event.enabled()));
        events.subscribe(MainEvent.SetTheme.class, event -> {
            setTheme(event.theme());
            settings.get(ApplicationSettings.THEME).set(event.theme());
        });
        events.subscribe(SettingsEvent.AfterLoad.class, event -> loadBounds(event.settings()));
        events.subscribe(SettingsEvent.BeforeSave.class, event -> {
            saveBounds(event.settings());
            event.settings().get(ApplicationSettings.FOCUS).set(snapshotFocus(editors, tools));
        });

        frame.addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowGainedFocus(WindowEvent e) {
                frame.removeWindowFocusListener(this);
                settings.get(ApplicationSettings.FOCUS).value().ifPresent(focus -> {
                    switch (focus) {
                        case FocusTarget.Editor(var path) -> editors.getEditor(path).ifPresent(Editor::setFocus);
                        case FocusTarget.Tool(var id) -> tools.focusPanel(id);
                    }
                });
            }
        });
    }

    private Optional<FocusTarget> snapshotFocus(EditorManager editors, ToolManager tools) {
        var owner = frame.getMostRecentFocusOwner();
        if (owner == null) {
            return Optional.empty();
        }
        return editors.findEditorPath(owner)
            .filter(path -> editors.getEditor(path)
                .filter(editor -> editor.getInput() instanceof ObjectIdHolder)
                .isPresent())
            .<FocusTarget>map(FocusTarget.Editor::new)
            .or(() -> tools.findPanelId(owner).map(FocusTarget.Tool::new));
    }

    private void loadBounds(Settings settings) {
        settings.get(ApplicationSettings.WINDOW).value().ifPresent(window -> {
            if (window.maximized()) {
                frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
            } else {
                frame.setBounds(window.x(), window.y(), window.width(), window.height());
            }
        });
    }

    private void saveBounds(Settings settings) {
        var bounds = frame.getBounds();
        var maximized = (frame.getExtendedState() & JFrame.MAXIMIZED_BOTH) == JFrame.MAXIMIZED_BOTH;
        var state = new ApplicationSettings.WindowState(bounds.x, bounds.y, bounds.width, bounds.height, maximized);
        settings.get(ApplicationSettings.WINDOW).set(Optional.of(state));
    }
}
