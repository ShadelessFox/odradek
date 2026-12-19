package sh.adelessfox.odradek.app.ui.settings;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;
import sh.adelessfox.odradek.game.decima.ObjectId;
import sh.adelessfox.odradek.serialization.*;
import sh.adelessfox.odradek.settings.SettingsKey;
import sh.adelessfox.odradek.ui.components.Splitter;
import sh.adelessfox.odradek.ui.editors.stack.EditorStackPath;
import sh.adelessfox.odradek.ui.tools.ToolState;

import javax.swing.*;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

public final class ApplicationSettings {
    public static final SettingsKey<Optional<WindowState>> WINDOW =
        SettingsKey.optionalOf("window", WindowState.CODEC);

    public static final SettingsKey<Optional<ToolState>> TOOLS =
        SettingsKey.optionalOf("tools", ToolState.CODEC);

    public static final SettingsKey<Optional<EditorState>> EDITORS =
        SettingsKey.optionalOf("editors", EditorState.CODEC);

    public static final SettingsKey<Theme> THEME =
        SettingsKey.of("theme", Codecs.enumOf(Theme.class), () -> Theme.LIGHT);

    public static final SettingsKey<Boolean> GRADIENT_BACKGROUND =
        SettingsKey.of("gradientBackground", Codecs.BOOLEAN, () -> true);

    public static final SettingsKey<Boolean> SHOW_OBJECT_PREVIEW =
        SettingsKey.of("showObjectPreview", Codecs.BOOLEAN, () -> true);

    public static final SettingsKey<Boolean> SHOW_OBJECT_TYPE_INFORMATION =
        SettingsKey.of("showObjectTypeInformation", Codecs.BOOLEAN, () -> false);

    public static final SettingsKey<Boolean> GETTING_STARTED_SHOWN =
        SettingsKey.of("gettingStartedShown", Codecs.BOOLEAN, () -> false);

    public static final SettingsKey<Boolean> SHOW_GETTING_STARTED_ON_STARTUP =
        SettingsKey.of("showGettingStartedOnStartup", Codecs.BOOLEAN, () -> false);

    public static final SettingsKey<Optional<FocusTarget>> FOCUS =
        SettingsKey.optionalOf("focus", FocusTarget.CODEC);

    private ApplicationSettings() {
    }

    public record WindowState(int x, int y, int width, int height, boolean maximized) {
        static final Codec<WindowState> CODEC = RecordCodecBuilder.<WindowState>of()
            .field("x", WindowState::x, Codecs.INT)
            .field("y", WindowState::y, Codecs.INT)
            .field("width", WindowState::width, Codecs.INT)
            .field("height", WindowState::height, Codecs.INT)
            .field("maximized", WindowState::maximized, Codecs.BOOLEAN)
            .build(WindowState::new);
    }

    public sealed interface FocusTarget {
        Codec<FocusTarget> CODEC = new Codec<>() {
            @Override
            public <V> V encode(FocusTarget input, CodecOps<V> ops) {
                return switch (input) {
                    case Tool(var id) -> ops.createMap(Map.of("tool", ops.create(id)));
                    case Editor(var path) -> ops.createMap(Map.of("editor", EditorStackPath.CODEC.encode(path, ops)));
                };
            }

            @Override
            public <V> FocusTarget decode(V input, CodecOps<V> ops) {
                var map = ops.getMap(input);
                if (map.containsKey("tool")) {
                    return new Tool(ops.getString(map.get("tool")));
                } else {
                    return new Editor(EditorStackPath.CODEC.decode(map.get("editor"), ops));
                }
            }
        };

        record Tool(String id) implements FocusTarget {
        }

        record Editor(EditorStackPath path) implements FocusTarget {
        }
    }

    public sealed interface EditorState {
        Codec<EditorState> CODEC = new EditorStateCodec();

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
            public Leaf {
                editors = List.copyOf(editors);
            }
        }

        /** A single editor with a history of opened objects. */
        record Editor(List<Entry> history, int selection) {
            public Editor {
                history = List.copyOf(history);
            }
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
