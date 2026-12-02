package sh.adelessfox.odradek.game.ds2.rtti.data;

import sh.adelessfox.odradek.game.ds2.rtti.DS2;

import java.util.OptionalInt;

/**
 * Decoded representation of {@link DS2.ProgramParameter#flags()}
 */
public record ProgramParameterFlags(
    Storage storage,
    DefaultValue defaultValue,
    boolean resetAfterEvaluate
) {
    private static final int INDEX_MASK = 0x007F_FFFF;
    private static final int SOURCE_MASK = 0x0780_0000;

    private static final int RESET_AFTER_EVALUATE = 0x0800_0000;
    private static final int POINTER_STORAGE = 0x1000_0000;
    private static final int UUID_STORAGE = 0x2000_0000;

    public static ProgramParameterFlags decode(int raw) {
        var storage = decodeStorage(raw);
        var defaultValue = decodeDefaultValue(raw);
        var resetAfterEvaluate = (raw & RESET_AFTER_EVALUATE) != 0;
        return new ProgramParameterFlags(storage, defaultValue, resetAfterEvaluate);
    }

    private static DefaultValue decodeDefaultValue(int raw) {
        var index = raw & INDEX_MASK;
        return switch (raw & SOURCE_MASK) {
            case 0x0000_0000 -> new DefaultValue.None();
            case 0x0080_0000 -> new DefaultValue.Binary(index);
            case 0x0100_0000 -> new DefaultValue.SoftObject(decodeIndex(index));
            case 0x0200_0000 -> new DefaultValue.HardObject(decodeIndex(index));
            case 0x0400_0000 -> new DefaultValue.Uuid(decodeIndex(index));
            default -> throw new IllegalArgumentException("Invalid source flags: " + Integer.toHexString(raw));
        };
    }

    private static Storage decodeStorage(int raw) {
        return switch (raw & (POINTER_STORAGE | UUID_STORAGE)) {
            case 0x0000_0000 -> Storage.DECLARED_TYPE;
            case 0x1000_0000 -> Storage.POINTER;
            case 0x2000_0000 -> Storage.UUID;
            default -> throw new IllegalArgumentException("Invalid storage flags: " + Integer.toHexString(raw));
        };
    }

    private static OptionalInt decodeIndex(int index) {
        return index == INDEX_MASK ? OptionalInt.empty() : OptionalInt.of(index);
    }

    public enum Storage {
        DECLARED_TYPE,
        POINTER,
        UUID
    }

    public sealed interface DefaultValue {
        record None() implements DefaultValue {
        }

        record Binary(int encodedIndex) implements DefaultValue {
        }

        record SoftObject(OptionalInt index) implements DefaultValue {
        }

        record HardObject(OptionalInt index) implements DefaultValue {
        }

        record Uuid(OptionalInt index) implements DefaultValue {
        }
    }
}
