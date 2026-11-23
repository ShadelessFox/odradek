package sh.adelessfox.odradek.game.hfw.middleware.jolt.physics.collision.shape;

import sh.adelessfox.odradek.game.hfw.middleware.jolt.JoltUtils;
import wtf.reversed.toolbox.collect.Ints;
import wtf.reversed.toolbox.collect.Shorts;
import wtf.reversed.toolbox.io.BinaryReader;

import java.io.IOException;
import java.util.List;

public class StaticCompoundShape extends CompoundShape {
    public record Node(
        Shorts boundsMinX,
        Shorts boundsMinY,
        Shorts boundsMinZ,
        Shorts boundsMaxX,
        Shorts boundsMaxY,
        Shorts boundsMaxZ,
        Ints nodeProperties
    ) {
        private static Node read(BinaryReader reader) throws IOException {
            var boundsMinX = reader.readShorts(4);
            var boundsMinY = reader.readShorts(4);
            var boundsMinZ = reader.readShorts(4);
            var boundsMaxX = reader.readShorts(4);
            var boundsMaxY = reader.readShorts(4);
            var boundsMaxZ = reader.readShorts(4);
            var nodeProperties = reader.readInts(4);

            return new Node(boundsMinX, boundsMinY, boundsMinZ, boundsMaxX, boundsMaxY, boundsMaxZ, nodeProperties);
        }
    }

    public List<Node> nodes;

    @Override
    public void restoreBinaryState(BinaryReader reader) throws IOException {
        super.restoreBinaryState(reader);

        nodes = JoltUtils.readObjects(reader, Node::read);
    }
}
