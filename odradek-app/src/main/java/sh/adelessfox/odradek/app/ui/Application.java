package sh.adelessfox.odradek.app.ui;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.extras.FlatSVGUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sh.adelessfox.odradek.app.ui.component.main.MainEvent;
import sh.adelessfox.odradek.app.ui.component.main.MainPresenter;
import sh.adelessfox.odradek.app.ui.component.main.MainView;
import sh.adelessfox.odradek.app.ui.component.onboarding.OnboardingDialog;
import sh.adelessfox.odradek.app.ui.menu.main.MainMenu;
import sh.adelessfox.odradek.app.ui.settings.ApplicationSettings;
import sh.adelessfox.odradek.app.ui.tools.bookmarks.data.BookmarkDataKeys;
import sh.adelessfox.odradek.app.ui.tools.bookmarks.data.BookmarkRepository;
import sh.adelessfox.odradek.data.DataContext;
import sh.adelessfox.odradek.event.DefaultEventBus;
import sh.adelessfox.odradek.event.EventBus;
import sh.adelessfox.odradek.game.Game;
import sh.adelessfox.odradek.game.decima.DecimaGame;
import sh.adelessfox.odradek.serialization.json.JsonOps;
import sh.adelessfox.odradek.settings.Settings;
import sh.adelessfox.odradek.settings.SettingsEvent;
import sh.adelessfox.odradek.settings.SettingsManager;
import sh.adelessfox.odradek.ui.actions.Actions;
import sh.adelessfox.odradek.ui.components.FrameBackgroundPainter;
import sh.adelessfox.odradek.ui.data.DataContexts;
import sh.adelessfox.odradek.ui.data.DataKeys;
import sh.adelessfox.odradek.ui.editors.stack.EditorStackManager;

import javax.swing.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.time.Duration;
import java.util.Optional;

public final class Application {
    private static final Logger log = LoggerFactory.getLogger(Application.class);
    private static boolean started;

    private Application() {
    }

    public static synchronized void start(ApplicationParameters params) throws IOException {
        if (started) {
            throw new IllegalStateException("Application is already running");
        }

        var game = (DecimaGame) Game.load(params.sourcePath());
        started = true;

        log.info("Starting the application");
        run(game, params);
    }

    private static void run(DecimaGame game, ApplicationParameters params) {
        var events = new DefaultEventBus();
        var settings = new SettingsManager(
            params.configPath().resolve("settings.json"),
            events,
            Application::runOnEdtAndWait,
            Optional.of(Duration.ofMinutes(5)));

        var context = new DataContext();
        context.put(ApplicationDataKeys.CONFIG_PATH, params.configPath());
        context.put(ApplicationDataKeys.SETTINGS, settings);
        context.put(DataKeys.EVENT_BUS, events);
        context.put(DataKeys.GAME, game);

        var theme = settings.get(ApplicationSettings.THEME).value();
        setTheme(theme);

        var editors = new EditorStackManager(context, JsonOps.INSTANCE);
        context.put(DataKeys.EDITOR_MANAGER, editors);

        var bookmarks = new BookmarkRepository(settings, events);
        context.put(BookmarkDataKeys.BOOKMARKS, bookmarks);

        var frame = new JFrame();
        var view = new MainView(editors, events, context);
        var presenter = new MainPresenter(editors, view, events, game);
        configureFrame(frame, presenter, context, events, params, settings);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> shutdown(settings, bookmarks, game), "Odradek Shutdown"));
        frame.setVisible(true);

        SwingUtilities.invokeLater(() -> {
            if (frame.isShowing() && OnboardingDialog.shouldShowOnStartup(settings)) {
                OnboardingDialog.showGuide(frame, settings);
            }
        });
    }

    private static void configureFrame(
        JFrame frame,
        MainPresenter presenter,
        DataContext context,
        EventBus events,
        ApplicationParameters params,
        SettingsManager settings
    ) {
        frame.setContentPane(presenter.getRoot());
        frame.setTitle("Odradek - " + params.sourcePath());
        frame.setIconImages(FlatSVGUtils.createWindowIconImages(Application.class.getResource("application.svg")));
        frame.setSize(1280, 720);
        frame.setLocationRelativeTo(null);
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                try {
                    settings.captureSnapshot();
                } catch (RuntimeException failure) {
                    log.error("Failed to capture settings before closing", failure);
                }
            }
        });

        var rootPane = frame.getRootPane();
        DataContexts.putDataContext(rootPane, context);
        Actions.installMenuBar(rootPane, MainMenu.ID, DataContexts.focusedComponent(context));
        JOptionPane.setRootFrame(frame);
        FrameBackgroundPainter.setEnabled(rootPane, settings.get(ApplicationSettings.GRADIENT_BACKGROUND).value());

        events.subscribe(MainEvent.class, event -> {
            switch (event) {
                case MainEvent.SetGradientBackground(var enabled) ->
                    FrameBackgroundPainter.setEnabled(rootPane, enabled);
                case MainEvent.SetTheme(var theme) -> {
                    setTheme(theme);
                    settings.get(ApplicationSettings.THEME).set(theme);
                }
                default -> { /* ignored */ }
            }
        });
        events.subscribe(SettingsEvent.class, event -> {
            switch (event) {
                case SettingsEvent.AfterLoad(var state) -> loadFrameSettings(state, frame);
                case SettingsEvent.BeforeSave(var state) -> saveFrameSettings(state, frame);
            }
        });
    }

    private static void setTheme(ApplicationSettings.Theme theme) {
        FlatLaf.setup(theme.createLookAndFeel());
        FlatLaf.updateUI();
    }

    private static void runOnEdtAndWait(Runnable task) {
        if (SwingUtilities.isEventDispatchThread()) {
            task.run();
            return;
        }
        try {
            SwingUtilities.invokeAndWait(task);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while capturing settings", e);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("Failed to capture settings on the EDT", e.getCause());
        }
    }

    private static void shutdown(SettingsManager settings, BookmarkRepository bookmarks, Game game) {
        try (settings) {
            settings.saveSnapshot();
        } catch (RuntimeException failure) {
            log.error("Failed to save settings", failure);
        }
        bookmarks.close();
        try {
            game.close();
        } catch (IOException failure) {
            log.error("Failed to close game", failure);
        }
    }

    private static void loadFrameSettings(Settings settings, JFrame frame) {
        settings.get(ApplicationSettings.WINDOW).value().ifPresent(window -> {
            if (window.maximized()) {
                frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
            } else {
                frame.setBounds(window.x(), window.y(), window.width(), window.height());
            }
        });
    }

    private static void saveFrameSettings(Settings settings, JFrame frame) {
        var bounds = frame.getBounds();
        var maximized = (frame.getExtendedState() & JFrame.MAXIMIZED_BOTH) == JFrame.MAXIMIZED_BOTH;
        var state = new ApplicationSettings.WindowState(bounds.x, bounds.y, bounds.width, bounds.height, maximized);
        settings.get(ApplicationSettings.WINDOW).set(Optional.of(state));
    }
}
