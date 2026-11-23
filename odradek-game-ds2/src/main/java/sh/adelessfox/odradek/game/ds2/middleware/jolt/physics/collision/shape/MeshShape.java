package sh.adelessfox.odradek.game.ds2.middleware.jolt.physics.collision.shape;

import sh.adelessfox.odradek.game.ds2.middleware.jolt.JoltUtils;
import sh.adelessfox.odradek.game.ds2.middleware.jolt.physics.collision.PhysicsMaterial;
import wtf.reversed.toolbox.collect.Bytes;
import wtf.reversed.toolbox.io.BinaryReader;

import java.io.IOException;

public class MeshShape extends Shape {
    public Bytes tree;
    public PhysicsMaterial[] materials;

    @Override
    public void restoreBinaryState(BinaryReader reader) throws IOException {
        super.restoreBinaryState(reader);

        tree = JoltUtils.readBytes(reader);
    }

    @Override
    public void restoreMaterialState(PhysicsMaterial[] materials) {
        this.materials = materials;
    }
}
