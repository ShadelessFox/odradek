package sh.adelessfox.odradek.game.ds2.converters.scene;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import sh.adelessfox.odradek.game.Converter;
import sh.adelessfox.odradek.game.ds2.game.DS2Game;
import sh.adelessfox.odradek.game.ds2.rtti.DS2;
import sh.adelessfox.odradek.game.ds2.rtti.data.ref.Ref;
import sh.adelessfox.odradek.geometry.*;
import sh.adelessfox.odradek.scene.Scene;
import wtf.reversed.toolbox.collect.Bytes;
import wtf.reversed.toolbox.io.BinaryReader;
import wtf.reversed.toolbox.math.Matrix4;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

abstract class BaseSceneConverter<T> implements Converter<T, Scene, DS2Game> {
    private static final Logger log = LoggerFactory.getLogger(BaseSceneConverter.class);

    static Model convertModel(
        List<Ref<DS2.ShadingGroup>> shadingGroups,
        List<Ref<DS2.PrimitiveResource>> primitiveResources,
        DS2.StreamingDataSource dataSource,
        DS2Game game
    ) {
        var reader = BinaryReader.wrap(game.readDataSource(dataSource));
        var primitives = new ArrayList<Mesh>(primitiveResources.size());

        assert shadingGroups.size() == primitiveResources.size();

        for (var primitive : Ref.unwrap(primitiveResources)) {
            if (primitive.startIndex() > 0) {
                throw new UnsupportedOperationException("startIndex > 0 is not supported");
            }

            var vertexArray = primitive.vertexArray().get();
            var indexArray = primitive.indexArray().get();

            var meshReader = new MeshReader();
            readVertices(vertexArray, reader, meshReader);
            readIndices(indexArray, reader, primitive.startIndex(), primitive.endIndex(), meshReader);

            primitives.add(meshReader.read());
        }

        if (reader.remaining() > 0) {
            throw new IllegalStateException("Not all data was read from the buffer");
        }

        return Model.of(primitives);
    }

    static Matrix4 toMat4(DS2.Mat34 matrix) {
        return new Matrix4(
            matrix.row0().x(), matrix.row1().x(), matrix.row2().x(), 0.f,
            matrix.row0().y(), matrix.row1().y(), matrix.row2().y(), 0.f,
            matrix.row0().z(), matrix.row1().z(), matrix.row2().z(), 0.f,
            matrix.row0().w(), matrix.row1().w(), matrix.row2().w(), 1.f
        );
    }

    static Matrix4 toMat4(DS2.WorldTransform transform) {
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
        DS2.VertexArrayResource object,
        BinaryReader reader,
        MeshReader meshReader
    ) {
        var weights = new ArrayList<Accessor>();
        var bones = new ArrayList<Accessor>();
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
                    case BlendIndices, BlendIndices2, BlendIndices3 -> bones.add(accessor);
                    default -> log.warn("Skipping unsupported element (semantic: {})", element.element());
                }
            }
        }

        switch (weights.size()) {
            case 0 -> { /* do nothing */ }
            case 1 -> meshReader.setWeights(weights.getFirst());
            default -> meshReader.setWeights(Accessor.ofInterleaved(weights));
        }

        switch (bones.size()) {
            case 0 -> { /* do nothing */ }
            case 1 -> meshReader.setBones(bones.getFirst());
            default -> meshReader.setBones(Accessor.ofInterleaved(bones));
        }
    }

    private static void readIndices(
        DS2.IndexArrayResource object,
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

    private static int lcm(int c) {
        int a = c;
        int b = 16;
        while (b != 0) {
            int t = b;
            b = a % b;
            a = t;
        }
        return (c << 4) / a;
    }

    private static long align(long value, int granularity) {
        int target = lcm(granularity);
        return Math.ceilDiv(value, target) * target;
    }
}
