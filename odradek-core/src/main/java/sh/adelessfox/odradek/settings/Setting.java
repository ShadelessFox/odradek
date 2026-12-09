package sh.adelessfox.odradek.settings;

/**
 * A setting with a non-null value. Optional settings represent absence with an empty {@link java.util.Optional}.
 *
 * @param <T> the type of the value
 */
public interface Setting<T> {
    /**
     * Retrieves the current value of the setting.
     *
     * @return the current value of the setting
     */
    T value();

    /**
     * Sets the value of the setting.
     *
     * @param value the new non-null value
     */
    void set(T value);

    /**
     * Resets the setting to its default value, specified by {@link SettingsKey}
     */
    void reset();
}
