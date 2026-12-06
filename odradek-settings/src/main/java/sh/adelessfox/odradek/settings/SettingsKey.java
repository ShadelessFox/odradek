package sh.adelessfox.odradek.settings;

import sh.adelessfox.odradek.serialization.Codec;
import sh.adelessfox.odradek.serialization.Codecs;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * A named setting with a codec and a default value.
 * Use {@link #optionalOf} for settings that may be absent.
 *
 * @param <T> the non-null setting value type
 */
public final class SettingsKey<T> {
    private final String name;
    private final Codec<T> codec;
    private final Supplier<? extends T> defaultSupplier;

    private SettingsKey(String name, Codec<T> codec, Supplier<? extends T> defaultSupplier) {
        this.name = name;
        this.codec = codec;
        this.defaultSupplier = defaultSupplier;
    }

    public static <T> SettingsKey<T> of(String name, Codec<T> codec, Supplier<? extends T> defaultSupplier) {
        return new SettingsKey<>(name, codec, defaultSupplier);
    }

    public static <T> SettingsKey<Optional<T>> optionalOf(String name, Codec<T> codec) {
        return of(name, Codecs.optional(codec), Optional::empty);
    }

    public static <T> SettingsKey<List<T>> listOf(String name, Codec<T> codec) {
        return of(name, Codecs.listOf(codec), List::of);
    }

    public String name() {
        return name;
    }

    public Codec<T> codec() {
        return codec;
    }

    T createDefault() {
        return defaultSupplier.get();
    }

    @Override
    public String toString() {
        return "SettingsKey[name=" + name + ", codec=" + codec + "]";
    }
}
