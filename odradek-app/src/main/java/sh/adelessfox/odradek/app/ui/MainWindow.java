package sh.adelessfox.odradek.app.ui;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.extras.FlatSVGUtils;
import sh.adelessfox.odradek.app.ui.component.main.MainEvent;
import sh.adelessfox.odradek.app.ui.component.onboarding.OnboardingDialog;
import sh.adelessfox.odradek.app.ui.menu.main.MainMenu;
import sh.adelessfox.odradek.app.ui.settings.ApplicationSettings;
import sh.adelessfox.odradek.data.DataContext;
import sh.adelessfox.odradek.event.EventBus;
import sh.adelessfox.odradek.settings.Settings;
import sh.adelessfox.odradek.settings.SettingsEvent;
import sh.adelessfox.odradek.ui.actions.Actions;
import sh.adelessfox.odradek.ui.components.FrameBackgroundPainter;
import sh.adelessfox.odradek.ui.data.DataContexts;
import sh.adelessfox.odradek.ui.data.DataKeys;

import javax.swing.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Optional;

final class MainWindow {
    private final JFrame frame = new JFrame();
    private final Settings settings;

    MainWindow(ApplicationParameters params, JComponent content, DataContext context) {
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

        bindEvents(context.require(DataKeys.EVENT_BUS));
    }

    void onClosing(Runnable capture) {
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                capture.run();
            }
        });
    }

    void show() {
        JOptionPane.setRootFrame(frame);
        frame.setVisible(true);
        SwingUtilities.invokeLater(() -> {
            if (frame.isShowing() && OnboardingDialog.shouldShowOnStartup(settings)) {
                OnboardingDialog.showGuide(frame, settings);
            }
        });
    }

    static void setTheme(ApplicationSettings.Theme theme) {
        FlatLaf.setup(theme.createLookAndFeel());
        FlatLaf.updateUI();
    }

    private void bindEvents(EventBus events) {
        events.subscribe(MainEvent.SetGradientBackground.class, event ->
            FrameBackgroundPainter.setEnabled(frame.getRootPane(), event.enabled()));
        events.subscribe(MainEvent.SetTheme.class, event -> {
            setTheme(event.theme());
            settings.get(ApplicationSettings.THEME).set(event.theme());
        });
        events.subscribe(SettingsEvent.AfterLoad.class, event -> loadBounds(event.settings()));
        events.subscribe(SettingsEvent.BeforeSave.class, event -> saveBounds(event.settings()));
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
