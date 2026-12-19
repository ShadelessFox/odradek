package sh.adelessfox.odradek.app.ui;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sh.adelessfox.odradek.app.ui.component.main.MainPresenter;
import sh.adelessfox.odradek.app.ui.component.main.MainView;
import sh.adelessfox.odradek.app.ui.component.onboarding.OnboardingDialog;
import sh.adelessfox.odradek.app.ui.settings.ApplicationSettings;
import sh.adelessfox.odradek.app.ui.tools.bookmarks.data.BookmarkDataKeys;
import sh.adelessfox.odradek.app.ui.tools.bookmarks.data.BookmarkRepository;
import sh.adelessfox.odradek.data.DataContext;
import sh.adelessfox.odradek.event.DefaultEventBus;
import sh.adelessfox.odradek.event.EventBus;
import sh.adelessfox.odradek.game.Game;
import sh.adelessfox.odradek.game.decima.DecimaGame;
import sh.adelessfox.odradek.serialization.json.JsonOps;
import sh.adelessfox.odradek.settings.SettingsManager;
import sh.adelessfox.odradek.ui.data.DataKeys;
import sh.adelessfox.odradek.ui.editors.stack.EditorStackManager;
import sh.adelessfox.odradek.ui.tools.ToolContainer;

import javax.swing.*;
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

        log.info("Starting the application");
        launch(params);
        started = true;
    }

    private static void launch(ApplicationParameters params) throws IOException {
        var game = Game.load(params.sourcePath());

        var events = new DefaultEventBus();
        var settings = new SettingsManager(
            params.configPath().resolve("settings.json"),
            events,
            Application::runOnEdtAndWait,
            Optional.of(Duration.ofMinutes(5)));
        MainWindow.setTheme(settings.get(ApplicationSettings.THEME).value());

        var bookmarks = new BookmarkRepository(settings, events);
        var context = createContext(params, game, settings, events, bookmarks);
        var editors = new EditorStackManager(context, JsonOps.INSTANCE);
        var tools = new ToolContainer(context);
        context.put(DataKeys.EDITOR_MANAGER, editors);

        var view = new MainView(editors, tools, events);
        var presenter = new MainPresenter(editors, view, events, (DecimaGame) game);
        var window = new MainWindow(params, presenter.getRoot(), context, editors, tools);
        showWindow(window, settings, bookmarks, game);
    }

    private static DataContext createContext(
        ApplicationParameters params,
        Game game,
        SettingsManager settings,
        EventBus events,
        BookmarkRepository bookmarks
    ) {
        var context = new DataContext();
        context.put(ApplicationDataKeys.CONFIG_PATH, params.configPath());
        context.put(ApplicationDataKeys.SETTINGS, settings);
        context.put(DataKeys.EVENT_BUS, events);
        context.put(DataKeys.GAME, game);
        context.put(BookmarkDataKeys.BOOKMARKS, bookmarks);
        return context;
    }

    private static void showWindow(
        MainWindow window,
        SettingsManager settings,
        BookmarkRepository bookmarks,
        Game game
    ) {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> shutdown(settings, bookmarks, game), "Odradek Shutdown"));
        window.onClosing(() -> save(settings));
        window.onOpened(() -> {
            if (OnboardingDialog.shouldShowOnStartup(settings)) {
                OnboardingDialog.showGuide(JOptionPane.getRootFrame(), settings);
            }
        });
        window.show();
    }

    private static void save(SettingsManager settings) {
        try {
            settings.captureSnapshot();
        } catch (RuntimeException failure) {
            log.error("Failed to capture settings before closing", failure);
        }
    }

    private static void shutdown(SettingsManager settings, BookmarkRepository bookmarks, Game game) {
        try (game; bookmarks; settings) {
            settings.saveSnapshot();
        } catch (RuntimeException | IOException failure) {
            log.error("Failed to shut down the application", failure);
        }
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
}
