package sh.adelessfox.odradek.game.ds2.middleware.jolt.physics.ragdoll;

import sh.adelessfox.odradek.game.ds2.middleware.jolt.physics.body.BodyCreationSettings;
import sh.adelessfox.odradek.game.ds2.middleware.jolt.physics.collision.GroupFilter;
import sh.adelessfox.odradek.game.ds2.middleware.jolt.physics.collision.PhysicsMaterial;
import sh.adelessfox.odradek.game.ds2.middleware.jolt.physics.collision.shape.Shape;
import sh.adelessfox.odradek.game.ds2.middleware.jolt.physics.constraints.ConstraintSettings;
import sh.adelessfox.odradek.game.ds2.middleware.jolt.physics.constraints.TwoBodyConstraintSettings;
import sh.adelessfox.odradek.game.ds2.middleware.jolt.skeleton.Skeleton;
import wtf.reversed.toolbox.io.BinaryReader;
import wtf.reversed.toolbox.io.BoolFormat;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class RagdollSettings {
    public static class Part {
        public BodyCreationSettings body;
        public TwoBodyConstraintSettings constraint;
    }

    public Skeleton skeleton;
    public List<Part> parts;

    public static RagdollSettings sRestoreFromBinaryState(BinaryReader reader) throws IOException {
        List<Shape> shapeMap = new ArrayList<>(1024);
        List<GroupFilter> groupFilterMap = new ArrayList<>(128);
        List<PhysicsMaterial> materialMap = new ArrayList<>(128);

        RagdollSettings settings = new RagdollSettings();
        settings.skeleton = Skeleton.restoreFromBinaryState(reader);
        settings.parts = reader.readObjects(
            reader.readInt(), r -> {
            Part part = new Part();
            part.body = BodyCreationSettings.sRestoreWithChildren(r, shapeMap, materialMap, groupFilterMap);

            boolean hasConstraint = r.readBool(BoolFormat.BYTE);
            if (hasConstraint) {
                part.constraint = (TwoBodyConstraintSettings) ConstraintSettings.restoreFromBinaryState(r);
            }

            return part;
        });

        return settings;
    }
}
