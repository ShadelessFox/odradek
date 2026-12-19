package sh.adelessfox.odradek.settings;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sh.adelessfox.odradek.event.EventBus;
import sh.adelessfox.odradek.serialization.Value;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Manages settings, providing methods to retrieve and modify settings values.
 * <p>
 * This class is thread-safe and supports automatic saving of settings to a specified file path.
 */
public final class SettingsManager implements Settings, AutoCloseable {
    private static final Logger log = LoggerFactory.getLogger(SettingsManager.class);

    private static final TypeToken<?> DOCUMENT_TYPE = TypeToken.getParameterized(Map.class, String.class, Value.class);
    private static final Gson GSON = new GsonBuilder()
        .setPrettyPrinting()
        .serializeNulls()
        .disableHtmlEscaping()
        .registerTypeHierarchyAdapter(Value.class, new ValueTypeAdapter())
        .create();

    private final Path path;
    private final EventBus eventBus;
    private final Consumer<Runnable> eventDispatcher;
    private Map<String, Value> document;
    private final Map<String, Entry<?>> entries = new HashMap<>();
    private ExecutorService autoSaveExecutor;
    private volatile boolean closed;

    public SettingsManager(
        Path path,
        EventBus eventBus,
        Optional<Duration> saveInterval
    ) {
        this(path, eventBus, Runnable::run, saveInterval);
    }

    public SettingsManager(
        Path path,
        EventBus eventBus,
        Consumer<Runnable> eventDispatcher,
        Optional<Duration> saveInterval
    ) {
        this.path = path;
        this.eventBus = eventBus;
        this.eventDispatcher = eventDispatcher;
        this.document = load(path);

        try {
            dispatchEvent(new SettingsEvent.AfterLoad(this));
        } catch (Exception e) {
            close();
            throw e;
        }

        synchronized (this) {
            // AfterLoad listeners can close the manager before startup completes
            if (saveInterval.isPresent() && !closed) {
                autoSaveExecutor = createAutoSaveExecutor(saveInterval.orElseThrow(), this::save);
            }
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public synchronized <T> Setting<T> get(SettingsKey<T> key) {
        var entry = entries.computeIfAbsent(key.name(), _ -> {
            T value = read(key);
            var setting = new MutableSetting<>(key, value);
            return new Entry<>(key, setting);
        });
        if (entry.key.codec() != key.codec()) {
            throw new IllegalArgumentException(
                "Incompatible settings keys: registered " + entry.key + ", requested " + key);
        }
        return (Setting<T>) entry.setting;
    }

    private <T> T read(SettingsKey<T> key) {
        var value = document.get(key.name());
        if (value == null || value == Value.Null.INSTANCE) {
            return key.createDefault();
        }
        try {
            return key.codec().decode(value);
        } catch (Exception e) {
            log.error("Error while reading setting '{}'", key.name(), e);
            return key.createDefault();
        }
    }

    private static Map<String, Value> load(Path path) {
        if (!Files.exists(path)) {
            return Map.of();
        }
        try (var reader = Files.newBufferedReader(path)) {
            @SuppressWarnings("unchecked")
            var document = (Map<String, Value>) GSON.fromJson(reader, DOCUMENT_TYPE);
            return document != null ? document : Map.of();
        } catch (Exception e) {
            log.error("Error while loading settings", e);
            return Map.of();
        }
    }

    /**
     * Notifies listeners with the {@link SettingsEvent.BeforeSave} event to give them a
     * chance to update settings, then persists changes to disk.
     *
     * @see #captureSnapshot()
     * @see #saveSnapshot()
     */
    public void save() {
        captureSnapshot();
        saveSnapshot();
    }

    /**
     * Notifies listeners with the {@link SettingsEvent.BeforeSave} event to give them a
     * chance to update settings, without writing to disk.
     */
    public void captureSnapshot() {
        if (closed) {
            return;
        }
        dispatchEvent(new SettingsEvent.BeforeSave(this));
    }

    /**
     * Writes previously captured settings without invoking listeners.
     */
    public synchronized void saveSnapshot() {
        if (closed) {
            return;
        }
        var snapshot = new LinkedHashMap<>(document);
        for (var entry : entries.values()) {
            snapshot.put(entry.key.name(), entry.encode());
        }
        try {
            Files.createDirectories(path.getParent());
            if (Files.exists(path)) {
                Files.copy(path, path.resolveSibling(path.getFileName() + ".bak"), StandardCopyOption.REPLACE_EXISTING);
            }
            try (var writer = Files.newBufferedWriter(path)) {
                GSON.toJson(snapshot, DOCUMENT_TYPE.getType(), writer);
            }
            document = snapshot;
        } catch (Exception e) {
            log.error("Error while saving settings", e);
        }
    }

    /**
     * Optionally stops automatic saving without actually saving settings and prevents all further interactions.
     * <p>
     * Call {@link #save()} before closing when settings should be persisted.
     */
    @Override
    public synchronized void close() {
        if (closed) {
            return;
        }
        closed = true;
        if (autoSaveExecutor != null) {
            autoSaveExecutor.shutdownNow();
            autoSaveExecutor = null;
        }
    }

    private void dispatchEvent(SettingsEvent event) {
        eventDispatcher.accept(() -> {
            if (!closed) {
                eventBus.publish(event);
            }
        });
    }

    private ExecutorService createAutoSaveExecutor(Duration interval, Runnable onSave) {
        Runnable autoSave = () -> {
            try {
                onSave.run();
            } catch (Exception e) {
                log.error("Failed to autosave settings", e);
            }
        };
        ThreadFactory threadFactory = r -> {
            var thread = new Thread(r);
            thread.setName("Odradek Settings Saver");
            return thread;
        };
        var millis = interval.toMillis();
        var executor = Executors.newSingleThreadScheduledExecutor(threadFactory);
        executor.scheduleAtFixedRate(autoSave, millis, millis, TimeUnit.MILLISECONDS);
        return executor;
    }

    private record Entry<T>(SettingsKey<T> key, MutableSetting<T> setting) {
        Value encode() {
            return key.codec().encode(setting.value());
        }
    }

    private static final class MutableSetting<T> implements Setting<T> {
        private final SettingsKey<T> key;
        private T value;

        private MutableSetting(SettingsKey<T> key, T value) {
            this.key = key;
            this.value = value;
        }

        @Override
        public synchronized T value() {
            return value;
        }

        @Override
        public synchronized void set(T value) {
            this.value = Objects.requireNonNull(value, "value");
        }

        @Override
        public synchronized void reset() {
            value = key.createDefault();
        }

        @Override
        public String toString() {
            return "MutableSetting[key=" + key + ", value=" + value + "]";
        }
    }
}
