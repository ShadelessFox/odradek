package sh.adelessfox.odradek.game.ds2.rtti.data;

import sh.adelessfox.odradek.game.ds2.rtti.DS2;

import java.util.OptionalInt;

/**
 * Decoded representation of {@link DS2.HwBindingHandle#handle()}
 */
public sealed interface HwBindingHandle {
    static HwBindingHandle decode(long handle) {
        var kind = (int) (handle & 0xF);
        var stages = DS2.EProgramTypeMask.valueOf((int) (handle >>> 4 & 0xF));
        return switch (kind) {
            case 1, 2, 3, 4, 5, 6, 7 -> decodeParameter(handle, kind, stages);
            case 8 -> decodeSrtEntry(handle, stages);
            default -> throw new IllegalArgumentException("Invalid binding handle kind: " + kind);
        };
    }

    private static SrtEntry decodeSrtEntry(long handle, DS2.EProgramTypeMask stages) {
        var slot = (int) (handle >>> 8 & 0x7);
        var constants = decodeParameterGroupIndex(handle, 11);
        var textures = decodeParameterGroupIndex(handle, 18);
        var samplers = decodeParameterGroupIndex(handle, 25);
        var buffers = decodeParameterGroupIndex(handle, 32);
        var rwTextures = decodeParameterGroupIndex(handle, 39);
        var rwBuffers = decodeParameterGroupIndex(handle, 46);
        var bvhs = decodeParameterGroupIndex(handle, 53);
        var bindingData = (int) (handle >>> 60 & 0xF);
        return new SrtEntry(stages, slot, constants, textures, samplers, buffers, rwTextures, rwBuffers, bvhs, bindingData);
    }

    private static HwBindingHandle decodeParameter(long handle, int kind, DS2.EProgramTypeMask stages) {
        var slot = (int) (handle >>> 8 & 0x3);
        var group = (int) (handle >>> 10 & 0x7F);
        var count = (int) (handle >>> 17 & 0x7FFF) + 1;
        var offset = decodeByteOffsetOrSize((int) (handle >>> 32 & 0xFFFF));
        var size = decodeByteOffsetOrSize((int) (handle >>> 48 & 0xFFFF));
        return switch (kind) {
            case 1 -> new Constant(stages, slot, group, count, offset, size);
            case 2 -> new Texture(stages, slot, group, count, offset, size);
            case 3 -> new Sampler(stages, slot, group, count, offset, size);
            case 4 -> new DataBuffer(stages, slot, group, count, offset, size);
            case 5 -> new RWTexture(stages, slot, group, count, offset, size);
            case 6 -> new RWDataBuffer(stages, slot, group, count, offset, size);
            case 7 -> new RayTraceBvh(stages, slot, group, count, offset, size);
            default -> throw new AssertionError();
        };
    }

    private static int decodeByteOffsetOrSize(int encoded) {
        return (encoded & 1) != 0 ? (encoded & 0xFFFE) << 4 : encoded;
    }

    private static OptionalInt decodeParameterGroupIndex(long handle, int shift) {
        var index = (int) (handle >>> shift & 0x7F);
        return index == 0x7F ? OptionalInt.empty() : OptionalInt.of(index);
    }

    DS2.EProgramTypeMask stageMask();

    int shaderInstanceSlot();

    sealed interface Parameter extends HwBindingHandle {
        int parameterGroupIndex();

        int unitCount();

        int byteOffsetInGroup();

        int byteSize();
    }

    record Constant(
        DS2.EProgramTypeMask stageMask,
        int shaderInstanceSlot,
        int parameterGroupIndex,
        int unitCount,
        int byteOffsetInGroup,
        int byteSize
    ) implements Parameter {
    }

    record Texture(
        DS2.EProgramTypeMask stageMask,
        int shaderInstanceSlot,
        int parameterGroupIndex,
        int unitCount,
        int byteOffsetInGroup,
        int byteSize
    ) implements Parameter {
    }

    record Sampler(
        DS2.EProgramTypeMask stageMask,
        int shaderInstanceSlot,
        int parameterGroupIndex,
        int unitCount,
        int byteOffsetInGroup,
        int byteSize
    ) implements Parameter {
    }

    record DataBuffer(
        DS2.EProgramTypeMask stageMask,
        int shaderInstanceSlot,
        int parameterGroupIndex,
        int unitCount,
        int byteOffsetInGroup,
        int byteSize
    ) implements Parameter {
    }

    record RWTexture(
        DS2.EProgramTypeMask stageMask,
        int shaderInstanceSlot,
        int parameterGroupIndex,
        int unitCount,
        int byteOffsetInGroup,
        int byteSize
    ) implements Parameter {
    }

    record RWDataBuffer(
        DS2.EProgramTypeMask stageMask,
        int shaderInstanceSlot,
        int parameterGroupIndex,
        int unitCount,
        int byteOffsetInGroup,
        int byteSize
    ) implements Parameter {
    }

    record RayTraceBvh(
        DS2.EProgramTypeMask stageMask,
        int shaderInstanceSlot,
        int parameterGroupIndex,
        int unitCount,
        int byteOffsetInGroup,
        int byteSize
    ) implements Parameter {
    }

    record SrtEntry(
        DS2.EProgramTypeMask stageMask,
        int shaderInstanceSlot,
        OptionalInt constantGroupIndex,
        OptionalInt textureGroupIndex,
        OptionalInt samplerGroupIndex,
        OptionalInt dataBufferGroupIndex,
        OptionalInt rwTextureGroupIndex,
        OptionalInt rwDataBufferGroupIndex,
        OptionalInt rayTraceBvhGroupIndex,
        int bindingDataIndex
    ) implements HwBindingHandle {
    }
}
