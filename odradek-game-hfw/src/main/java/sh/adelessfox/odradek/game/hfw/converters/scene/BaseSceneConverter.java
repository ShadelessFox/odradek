package sh.adelessfox.odradek.game.hfw.converters.scene;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sh.adelessfox.odradek.game.Converter;
import sh.adelessfox.odradek.game.hfw.game.HFWGame;
import sh.adelessfox.odradek.game.hfw.rtti.HFW;
import sh.adelessfox.odradek.game.hfw.rtti.data.ref.Ref;
import sh.adelessfox.odradek.geometry.*;
import sh.adelessfox.odradek.scene.Scene;
import wtf.reversed.toolbox.collect.Bytes;
import wtf.reversed.toolbox.collect.Shorts;
import wtf.reversed.toolbox.io.BinaryReader;
import wtf.reversed.toolbox.math.Matrix4;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

abstract class BaseSceneConverter<T> implements Converter<T, Scene, HFWGame> {
    private static final Logger log = LoggerFactory.getLogger(BaseSceneConverter.class);

    static Model convertModel(
        List<Ref<HFW.ShadingGroup>> shadingGroups,
        List<Ref<HFW.PrimitiveResource>> primitiveResources,
        HFW.StreamingDataSource dataSource,
        HFWGame game
    ) {
        var reader = BinaryReader.wrap(game.readDataSource(dataSource));
        var meshes = new ArrayList<Mesh>(primitiveResources.size());

        assert shadingGroups.size() == primitiveResources.size();

        for (int i = 0; i < shadingGroups.size(); i++) {
            var primitive = primitiveResources.get(i).get();

            if (primitive.startIndex() > 0) {
                throw new UnsupportedOperationException("startIndex > 0 is not supported");
            }

            var vertexArray = primitive.vertexArray().get();
            var indexArray = primitive.indexArray().get();

            var meshReader = new MeshReader();
            readVertices(vertexArray, reader, meshReader);
            readIndices(indexArray, reader, primitive.startIndex(), primitive.endIndex(), meshReader);

            meshes.add(meshReader.read());
        }

        if (reader.remaining() > 0) {
            throw new IllegalStateException("Not all data was read from the buffer");
        }

        return Model.of(meshes);
    }

    static Model convertHairMesh(HFW.HairSkinnedMesh mesh, HFWGame game) {
        var reader = new MeshReader()
            .setPositions(buildBufferAccessor(mesh.skinnedPositionDataBufferResource().get()).resize(3))
            .setWeights(buildBufferAccessor(mesh.skinnedBlendWeightsDataBufferResource().get()))
            .setBones(buildHairJointsAccessor(mesh.skinnedBlendIndicesDataBufferResource().get()));

        var vertexArray = mesh.skinnedVertexArray().get();
        readVertices(vertexArray, null, reader);

        var indexArray = mesh.skinnedIndexArray().get();
        readIndices(indexArray, null, 0, indexArray.count(), reader);

        return Model.of(reader.read());
    }

    private static Accessor buildHairJointsAccessor(HFW.DataBufferResource buffer) {
        var accessor = buildBufferAccessor(buffer);
        var view = accessor.asShortView();

        var output = Shorts.allocate(accessor.count() * 4);

        // TODO: Figure what might've affected the order
        for (int i = 0; i < accessor.count(); i++) {
            output
                .set(i * 4, view.get(i, 1))
                .set(i * 4 + 1, view.get(i, 0));
        }

        return Accessor.of(output.asBytes(), new Type.I16(4, true, false), accessor.count());
    }

    private static Accessor buildBufferAccessor(HFW.DataBufferResource buffer) {
        if (buffer.isStreaming()) {
            throw new UnsupportedOperationException("Streaming buffers are not supported");
        }

        int count = buffer.count();
        var data = buffer.data();

        return switch (buffer.format().unwrap()) {
            case R_FLOAT_32 -> Accessor.of(data, new Type.F32(1), count);
            case RG_FLOAT_32 -> Accessor.of(data, new Type.F32(2), count);
            case RGB_FLOAT_32 -> Accessor.of(data, new Type.F32(3), count);
            case RGBA_FLOAT_32 -> Accessor.of(data, new Type.F32(4), count);
            case RGBA_UINT_16 -> Accessor.of(data, new Type.I16(4, true, false), count);
            case RGBA_UINT_8 -> Accessor.of(data, new Type.I8(4, true, false), count);
            default -> throw new IllegalStateException("Unsupported buffer format: " + buffer.format());
        };
    }

    static Matrix4 toMat4(HFW.Mat34 matrix) {
        return new Matrix4(
            matrix.row0().x(), matrix.row1().x(), matrix.row2().x(), 0.f,
            matrix.row0().y(), matrix.row1().y(), matrix.row2().y(), 0.f,
            matrix.row0().z(), matrix.row1().z(), matrix.row2().z(), 0.f,
            matrix.row0().w(), matrix.row1().w(), matrix.row2().w(), 1.f
        );
    }

    static Matrix4 toMat4(HFW.WorldTransform transform) {
        var rot = transform.orientation();
        var pos = transform.position();
        return new Matrix4(
            rot.col0().x(), rot.col0().y(), rot.col0().z(), 0.f,
            rot.col1().x(), rot.col1().y(), rot.col1().z(), 0.f,
            rot.col2().x(), rot.col2().y(), rot.col2().z(), 0.f,
            (float) pos.x(), (float) pos.y(), (float) pos.z(), 1.f
        );
    }

    private static void readVertices(
        HFW.VertexArrayResource object,
        BinaryReader reader,
        MeshReader meshReader
    ) {
        var weights = new ArrayList<Accessor>();
        var joints = new ArrayList<Accessor>();
        var count = object.count();

        for (var stream : object.streams()) {
            var stride = stream.stride();

            Bytes view;
            if (object.isStreaming()) {
                view = readBufferAligned(reader, count, stride);
            } else {
                view = stream.data();
            }

            for (var element : stream.elements()) {
                int offset = Byte.toUnsignedInt(element.offset());
                int components = element.slotsUsed();

                var type = switch (element.storageType().unwrap()) {
                    case UnsignedByte -> new Type.I8(components, true, false);
                    case UnsignedByteNormalized -> new Type.I8(components, true, true);
                    case SignedShort -> new Type.I16(components, false, false);
                    case SignedShortNormalized -> new Type.I16(components, false, true);
                    case UnsignedShort -> new Type.I16(components, true, false);
                    case UnsignedShortNormalized -> new Type.I16(components, true, true);
                    case HalfFloat -> new Type.F16(components);
                    case Float -> new Type.F32(components);
                    case X10Y10Z10W2Normalized -> new Type.X10Y10Z10W2(components, false, true);
                    case X10Y10Z10W2UNorm -> new Type.X10Y10Z10W2(components, true, true);
                    default -> {
                        log.warn(
                            "Skipping unsupported element (semantic: {}, format: {})",
                            element.element(),
                            element.storageType());
                        yield null;
                    }
                };

                if (type == null) {
                    continue;
                }

                var accessor = Accessor.of(view, offset, stride, type, count);
                switch (element.element().unwrap()) {
                    case Pos -> meshReader.setPositions(accessor);
                    case Tangent -> meshReader.setTangents(accessor);
                    case Normal -> meshReader.setNormals(accessor);
                    case Color -> meshReader.addColor(accessor);
                    case UV0, UV1, UV2, UV3, UV4, UV5, UV6 -> meshReader.addTexCoord(accessor);
                    case BlendWeights, BlendWeights2, BlendWeights3 -> weights.add(accessor);
                    case BlendIndices, BlendIndices2, BlendIndices3 -> joints.add(accessor);
                    default -> log.warn("Skipping unsupported element (semantic: {})", element.element());
                }
            }
        }

        switch (weights.size()) {
            case 0 -> { /* do nothing */ }
            case 1 -> meshReader.setWeights(weights.getFirst());
            default -> meshReader.setWeights(Accessor.ofInterleaved(weights));
        }

        switch (joints.size()) {
            case 0 -> { /* do nothing */ }
            case 1 -> meshReader.setBones(joints.getFirst());
            default -> meshReader.setBones(Accessor.ofInterleaved(joints));
        }
    }

    private static void readIndices(
        HFW.IndexArrayResource object,
        BinaryReader reader,
        int startIndex,
        int endIndex,
        MeshReader meshReader
    ) {
        var type = switch (object.format().unwrap()) {
            case Index16 -> new Type.I16(1, true, false);
            case Index32 -> new Type.I32(1, true, false);
        };

        var count = object.count();
        var stride = object.format().unwrap().stride();

        Bytes view;
        if (object.isStreaming()) {
            view = readBufferAligned(reader, count, stride);
        } else {
            view = object.data();
        }

        var accessor = Accessor.of(view, startIndex * stride, stride, type, endIndex - startIndex);
        meshReader.setIndices(accessor);
    }

    private static Bytes readBufferAligned(BinaryReader reader, int count, int stride) {
        try {
            return reader
                .position(align(reader.position(), stride))
                .readBytes(Math.multiplyExact(count, stride));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static long align(long value, int alignment) {
        return Math.ceilDiv(value, alignment) * alignment;
    }
}
