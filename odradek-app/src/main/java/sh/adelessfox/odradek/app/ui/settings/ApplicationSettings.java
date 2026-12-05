package sh.adelessfox.odradek.app.ui.settings;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.google.gson.annotations.JsonAdapter;
import sh.adelessfox.odradek.app.ui.settings.adapters.EditorStateAdapter;
import sh.adelessfox.odradek.game.decima.ObjectId;
import sh.adelessfox.odradek.serialization.CodecPayload;
import sh.adelessfox.odradek.settings.SettingsKey;
import sh.adelessfox.odradek.ui.components.Splitter;
import sh.adelessfox.odradek.ui.tools.ToolState;

import javax.swing.*;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public final class ApplicationSettings {
    public static final SettingsKey<Optional<WindowState>> WINDOW =
        SettingsKey.optionalOf("window", WindowState.class);

    public static final SettingsKey<Optional<ToolState>> TOOLS =
        SettingsKey.optionalOf("tools", ToolState.class);

    public static final SettingsKey<Optional<EditorState>> EDITORS =
        SettingsKey.optionalOf("editors", EditorState.class);

    public static final SettingsKey<Theme> THEME =
        SettingsKey.of("theme", Theme.class, () -> Theme.LIGHT);

    public static final SettingsKey<Boolean> GRADIENT_BACKGROUND =
        SettingsKey.of("gradientBackground", Boolean.class, () -> true);

    public static final SettingsKey<Boolean> SHOW_OBJECT_PREVIEW =
        SettingsKey.of("showObjectPreview", Boolean.class, () -> true);

    public static final SettingsKey<Boolean> SHOW_OBJECT_TYPE_INFORMATION =
        SettingsKey.of("showObjectTypeInformation", Boolean.class, () -> false);

    public static final SettingsKey<Boolean> GETTING_STARTED_SHOWN =
        SettingsKey.of("gettingStartedShown", Boolean.class, () -> false);

    public static final SettingsKey<Boolean> SHOW_GETTING_STARTED_ON_STARTUP =
        SettingsKey.of("showGettingStartedOnStartup", Boolean.class, () -> false);

    private ApplicationSettings() {
    }

    public record WindowState(int x, int y, int width, int height, boolean maximized) {
    }

    @JsonAdapter(EditorStateAdapter.class)
    public sealed interface EditorState {
        /** A split container with two child containers. */
        record Split(
            EditorState left,
            EditorState right,
            Splitter.Orientation orientation,
            double proportion
        ) implements EditorState {
        }

        /** A stack with a list of editors. */
        record Leaf(List<Editor> editors, int selection) implements EditorState {
        }

        /** A single editor with a history of opened objects. */
        record Editor(List<Entry> history, int selection) {
        }

        /** An object's opaque editor state, owned by this snapshot. */
        record Entry(ObjectId objectId, Optional<CodecPayload<?>> state) {
        }
    }

    public enum Theme {
        LIGHT(FlatLightLaf::new),
        DARK(FlatDarkLaf::new);

        private final Supplier<LookAndFeel> factory;

        Theme(Supplier<LookAndFeel> factory) {
            this.factory = factory;
        }

        public LookAndFeel createLookAndFeel() {
            return factory.get();
        }

        @Override
        public String toString() {
            return switch (this) {
                case LIGHT -> "Light";
                case DARK -> "Dark";
            };
        }
    }
}
