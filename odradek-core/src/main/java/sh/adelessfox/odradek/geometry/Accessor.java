package sh.adelessfox.odradek.geometry;

import wtf.reversed.toolbox.collect.Bytes;
import wtf.reversed.toolbox.collect.Floats;
import wtf.reversed.toolbox.collect.Ints;

import java.util.List;
import java.util.Objects;

public sealed interface Accessor {
    /**
     * Creates a new accessor sharing the given bytes, interpreted as little endian.
     *
     * @param bytes  the logical byte slice to read from
     * @param offset the offset in bytes from the start of the slice to the first element
     * @param stride the stride in bytes between elements; {@code 0} repeats the same element
     * @param type   the type of the elements
     * @param count  the number of elements
     * @return a new accessor sharing the given bytes, not an immutable snapshot
     */
    static Accessor of(Bytes bytes, int offset, int stride, Type type, int count) {
        Objects.checkIndex(offset, bytes.length());
        int sliceLength = OfBytes.requiredSize(stride, count, type);
        var slice = bytes.slice(offset, sliceLength);
        return new OfBytes(slice, stride, type, count);
    }

    /**
     * Creates a tightly packed accessor sharing the given bytes, interpreted as little endian.
     *
     * @param bytes  the logical byte slice to read from
     * @param offset the offset in bytes from the start of the slice to the first element
     * @param type   the type of the elements
     * @param count  the number of elements
     * @return a new accessor sharing the given bytes
     */
    static Accessor of(Bytes bytes, int offset, Type type, int count) {
        return of(bytes, offset, OfBytes.byteSize(type), type, count);
    }

    /**
     * Creates a tightly packed accessor sharing the given bytes, interpreted as little endian.
     *
     * @param bytes the logical byte slice to read from
     * @param type  the type of the elements
     * @param count the number of elements
     * @return a new accessor sharing the given bytes
     */
    static Accessor of(Bytes bytes, Type type, int count) {
        return of(bytes, 0, type, count);
    }

    /**
     * Creates a new accessor by interleaving the given accessors.
     * <p>
     * The accessors must have the same type and count.
     * <p>
     * Consider a case with two accessors of type {@code I32[4]} and {@code I32[2]}, respectively.
     * By interleaving them, a new accessor of type {@code I32[6]} will be created, where
     * the first {@code 4} components come from the first accessor and the last {@code 2} components
     * come from the second accessor.
     *
     * @param accessors the accessors to interleave; must not be empty
     * @return a new accessor that interleaves the given accessors
     */
    static Accessor ofInterleaved(List<? extends Accessor> accessors) {
        if (accessors.isEmpty()) {
            throw new IllegalArgumentException("accessors cannot be empty");
        }
        var type = accessors.getFirst().type();
        var count = accessors.getFirst().count();
        return new OfInterleaved(accessors, type, count);
    }

    Type type();

    int count();

    default int componentCount() {
        return type().components();
    }

    /**
     * Resizes this accessor to have the given number of components per element.
     *
     * @param componentCount the new number of components per element;
     *                       must be less than or equal to the current component count
     * @return a new accessor with the given number of components per element
     * @throws UnsupportedOperationException if the new component count is greater than the current component count
     */
    Accessor resize(int componentCount);

    default Bytes toBytes() {
        var view = asByteView();
        var bytes = Bytes.allocate(Math.multiplyExact(count(), componentCount()));
        for (int i = 0; i < count(); i++) {
            for (int j = 0; j < componentCount(); j++) {
                bytes.set(i * componentCount() + j, view.get(i, j));
            }
        }
        return bytes;
    }

    default Ints toInts() {
        var view = asIntView();
        var ints = Ints.allocate(Math.multiplyExact(count(), componentCount()));
        for (int i = 0; i < count(); i++) {
            for (int j = 0; j < componentCount(); j++) {
                ints.set(i * componentCount() + j, view.get(i, j));
            }
        }
        return ints;
    }

    default Floats toFloats() {
        var view = asFloatView();
        var floats = Floats.allocate(Math.multiplyExact(count(), componentCount()));
        for (int i = 0; i < count(); i++) {
            for (int j = 0; j < componentCount(); j++) {
                floats.set(i * componentCount() + j, view.get(i, j));
            }
        }
        return floats;
    }

    default Floats toFloatsUnitSum() {
        return toFloatsNormalized(false);
    }

    default Floats toFloatsUnitLength() {
        return toFloatsNormalized(true);
    }

    private Floats toFloatsNormalized(boolean byLength) {
        var view = asFloatView();
        var floats = Floats.allocate(Math.multiplyExact(count(), componentCount()));
        for (int i = 0; i < count(); i++) {
            double sum = 0;
            for (int j = 0; j < componentCount(); j++) {
                float value = view.get(i, j);
                floats.set(i * componentCount() + j, value);
                sum += byLength ? (double) value * value : value;
            }
            double divisor = byLength ? Math.sqrt(sum) : sum;
            if (divisor == 0) {
                continue;
            }
            for (int j = 0; j < componentCount(); j++) {
                int index = i * componentCount() + j;
                floats.set(index, (float) (floats.get(index) / divisor));
            }
        }
        return floats;
    }

    default ByteView asByteView() {
        return switch (type()) {
            case Type.I8 x -> ByteView.of(this, x);
            default -> throw new UnsupportedOperationException("Unsupported type for byte view: " + type());
        };
    }

    default ShortView asShortView() {
        return switch (type()) {
            case Type.I8 x -> ShortView.of(this, x);
            case Type.I16 x -> ShortView.of(this, x);
            default -> throw new UnsupportedOperationException("Unsupported type for short view: " + type());
        };
    }

    default IntView asIntView() {
        return switch (type()) {
            case Type.I8 x -> IntView.of(this, x);
            case Type.I16 x -> IntView.of(this, x);
            case Type.I32 x -> IntView.of(this, x);
            default -> throw new UnsupportedOperationException("Unsupported type for int view: " + type());
        };
    }

    default FloatView asFloatView() {
        return switch (type()) {
            case Type.I8 x -> FloatView.of(this, x);
            case Type.I16 x -> FloatView.of(this, x);
            case Type.I32 x -> FloatView.of(this, x);
            case Type.F16 x -> FloatView.of(this, x);
            case Type.F32 x -> FloatView.of(this, x);
            case Type.X10Y10Z10W2 x -> FloatView.of(this, x);
        };
    }

    byte getByte(int elementIndex, int componentIndex);

    short getShort(int elementIndex, int componentIndex);

    int getInt(int elementIndex, int componentIndex);

    float getFloat(int elementIndex, int componentIndex);

    record OfBytes(Bytes bytes, int stride, Type type, int count) implements Accessor {
        public OfBytes {
            bytes = bytes.slice(0, requiredSize(stride, count, type));
        }

        @Override
        public Accessor resize(int componentCount) {
            if (componentCount() == componentCount) {
                return this;
            }
            if (componentCount > componentCount()) {
                throw new UnsupportedOperationException("can't resize to a type with more components");
            }
            return new OfBytes(bytes, stride, type.withComponents(componentCount), count);
        }

        @Override
        public byte getByte(int elementIndex, int componentIndex) {
            return bytes.get(positionFor(elementIndex, componentIndex));
        }

        @Override
        public short getShort(int elementIndex, int componentIndex) {
            return bytes.getShort(positionFor(elementIndex, componentIndex));
        }

        @Override
        public int getInt(int elementIndex, int componentIndex) {
            return bytes.getInt(positionFor(elementIndex, componentIndex));
        }

        @Override
        public float getFloat(int elementIndex, int componentIndex) {
            return bytes.getFloat(positionFor(elementIndex, componentIndex));
        }

        private int positionFor(int elementIndex, int componentIndex) {
            Objects.checkIndex(elementIndex, count);
            Objects.checkIndex(componentIndex, type.components());

            return (elementIndex * stride) + (componentIndex * componentByteSize(type));
        }

        private static int requiredSize(int stride, int count, Type type) {
            if (stride < 0) {
                throw new IllegalArgumentException("stride must be non-negative");
            }
            if (count < 1) {
                throw new IllegalArgumentException("count must be at least 1");
            }
            return Math.addExact(Math.multiplyExact(stride, count - 1), byteSize(type));
        }

        private static int componentByteSize(Type type) {
            return switch (type) {
                case Type.I8 _ -> Byte.BYTES;
                case Type.I16 _ -> Short.BYTES;
                case Type.I32 _ -> Integer.BYTES;
                case Type.F16 _ -> Short.BYTES;
                case Type.F32 _ -> Float.BYTES;
                case Type.X10Y10Z10W2 _ -> Integer.BYTES;
            };
        }

        private static int byteSize(Type type) {
            return switch (type) {
                case Type.I8 x -> Math.multiplyExact(Byte.BYTES, x.components());
                case Type.I16 x -> Math.multiplyExact(Short.BYTES, x.components());
                case Type.I32 x -> Math.multiplyExact(Integer.BYTES, x.components());
                case Type.F16 x -> Math.multiplyExact(Short.BYTES, x.components());
                case Type.F32 x -> Math.multiplyExact(Float.BYTES, x.components());
                case Type.X10Y10Z10W2 _ -> Integer.BYTES;
            };
        }
    }

    record OfInterleaved(List<? extends Accessor> accessors, Type type, int count) implements Accessor {
        public OfInterleaved {
            if (accessors.isEmpty()) {
                throw new IllegalArgumentException("accessors cannot be empty");
            }
            var first = accessors.getFirst();
            if (first.type() != type) {
                throw new IllegalArgumentException("type must match the type of the accessors");
            }
            if (first.count() != count) {
                throw new IllegalArgumentException("count must match the count of the accessors");
            }
            int components = 0;
            for (var accessor : accessors) {
                if (accessor.type().getClass() != first.type().getClass()
                    || accessor.type().normalized() != first.type().normalized()
                    || accessor.type().unsigned() != first.type().unsigned()
                ) {
                    throw new IllegalArgumentException("all accessors must have the same type");
                }
                if (accessor.count() != first.count()) {
                    throw new IllegalArgumentException("all accessors must have the same count");
                }
                components += accessor.type().components();
            }
            accessors = List.copyOf(accessors);
            type = type.withComponents(components);
        }

        @Override
        public Accessor resize(int componentCount) {
            throw new UnsupportedOperationException("reshape of interleaved accessors is not supported");
        }

        @Override
        public byte getByte(int elementIndex, int componentIndex) {
            return accessorFor(componentIndex).getByte(elementIndex, componentIndex % 4);
        }

        @Override
        public short getShort(int elementIndex, int componentIndex) {
            return accessorFor(componentIndex).getShort(elementIndex, componentIndex % 4);
        }

        @Override
        public int getInt(int elementIndex, int componentIndex) {
            return accessorFor(componentIndex).getInt(elementIndex, componentIndex % 4);
        }

        @Override
        public float getFloat(int elementIndex, int componentIndex) {
            return accessorFor(componentIndex).getFloat(elementIndex, componentIndex % 4);
        }

        private Accessor accessorFor(int componentIndex) {
            return accessors.get(componentIndex / 4);
        }
    }

    @FunctionalInterface
    interface ByteView {
        @SuppressWarnings("unused")
        static ByteView of(Accessor accessor, Type.I8 type) {
            return accessor::getByte;
        }

        byte get(int elementIndex, int componentIndex);
    }

    @FunctionalInterface
    interface ShortView {
        static ShortView of(Accessor accessor, Type.I8 type) {
            if (type.unsigned()) {
                return (e, c) -> (short) Byte.toUnsignedInt(accessor.getByte(e, c));
            } else {
                return accessor::getByte;
            }
        }

        @SuppressWarnings("unused")
        static ShortView of(Accessor accessor, Type.I16 type) {
            return accessor::getShort;
        }

        short get(int elementIndex, int componentIndex);
    }

    @FunctionalInterface
    interface IntView {
        static IntView of(Accessor accessor, Type.I8 type) {
            if (type.unsigned()) {
                return (e, c) -> Byte.toUnsignedInt(accessor.getByte(e, c));
            } else {
                return accessor::getByte;
            }
        }

        static IntView of(Accessor accessor, Type.I16 type) {
            if (type.unsigned()) {
                return (e, c) -> Short.toUnsignedInt(accessor.getShort(e, c));
            } else {
                return accessor::getShort;
            }
        }

        @SuppressWarnings("unused")
        static IntView of(Accessor accessor, Type.I32 type) {
            return accessor::getInt;
        }

        int get(int elementIndex, int componentIndex);
    }

    @FunctionalInterface
    interface FloatView {
        static FloatView of(Accessor accessor, Type.I8 type) {
            if (type.unsigned()) {
                if (type.normalized()) {
                    return (e, c) -> Byte.toUnsignedInt(accessor.getByte(e, c)) / 255f;
                } else {
                    return (e, c) -> Byte.toUnsignedInt(accessor.getByte(e, c));
                }
            } else {
                if (type.normalized()) {
                    return (e, c) -> Math.max(-1f, accessor.getByte(e, c) / 127f);
                } else {
                    return accessor::getByte;
                }
            }
        }

        static FloatView of(Accessor accessor, Type.I16 type) {
            if (type.unsigned()) {
                if (type.normalized()) {
                    return (e, c) -> Short.toUnsignedInt(accessor.getShort(e, c)) / 65535f;
                } else {
                    return (e, c) -> Short.toUnsignedInt(accessor.getShort(e, c));
                }
            } else {
                if (type.normalized()) {
                    return (e, c) -> Math.max(-1f, accessor.getShort(e, c) / 32767f);
                } else {
                    return accessor::getShort;
                }
            }
        }

        static FloatView of(Accessor accessor, Type.I32 type) {
            if (type.unsigned()) {
                if (type.normalized()) {
                    return (e, c) -> (float) (Integer.toUnsignedLong(accessor.getInt(e, c)) / 4294967295.0);
                } else {
                    return (e, c) -> Integer.toUnsignedLong(accessor.getInt(e, c));
                }
            } else {
                if (type.normalized()) {
                    return (e, c) -> (float) Math.max(-1f, accessor.getInt(e, c) / 2147483647.0);
                } else {
                    return accessor::getInt;
                }
            }
        }

        @SuppressWarnings("unused")
        static FloatView of(Accessor accessor, Type.F16 type) {
            return (e, c) -> Float.float16ToFloat(accessor.getShort(e, c));
        }

        @SuppressWarnings("unused")
        static FloatView of(Accessor accessor, Type.F32 type) {
            return accessor::getFloat;
        }

        static FloatView of(Accessor accessor, Type.X10Y10Z10W2 type) {
            if (!type.normalized()) {
                throw new UnsupportedOperationException("X10Y10Z10W2 type must be normalized for float view");
            }
            if (type.unsigned()) {
                return ofX10Y10Z10W2UnsignedNormalized(accessor);
            } else {
                return ofX10Y10Z10W2SignedNormalized(accessor);
            }
        }

        private static FloatView ofX10Y10Z10W2SignedNormalized(Accessor accessor) {
            return (e, c) -> {
                var value = accessor.getInt(e, 0);
                return switch (c) {
                    case 0 -> Math.max(-1f, (value << 22 >> 22) / 511f);
                    case 1 -> Math.max(-1f, (value << 12 >> 22) / 511f);
                    case 2 -> Math.max(-1f, (value << +2 >> 22) / 511f);
                    case 3 -> Math.max(-1f, (value >> 30));
                    default -> Objects.checkIndex(c, 4);
                };
            };
        }

        private static FloatView ofX10Y10Z10W2UnsignedNormalized(Accessor accessor) {
            return (e, c) -> {
                var value = accessor.getInt(e, 0);
                return switch (c) {
                    case 0 -> (value >>> +0 & 1023) / 1023f;
                    case 1 -> (value >>> 10 & 1023) / 1023f;
                    case 2 -> (value >>> 20 & 1023) / 1023f;
                    case 3 -> (value >>> 30) / 3f;
                    default -> Objects.checkIndex(c, 4);
                };
            };
        }

        float get(int elementIndex, int componentIndex);
    }
}
