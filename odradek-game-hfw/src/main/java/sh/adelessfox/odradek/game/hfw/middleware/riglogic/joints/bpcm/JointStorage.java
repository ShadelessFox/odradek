package sh.adelessfox.odradek.game.hfw.middleware.riglogic.joints.bpcm;

import wtf.reversed.toolbox.collect.Shorts;
import wtf.reversed.toolbox.io.BinaryReader;

import java.io.IOException;
import java.util.List;

public record JointStorage(
    Shorts values,
    Shorts inputIndices,
    Shorts outputIndices,
    List<LODRegion> lodRegions,
    List<JointGroup> jointGroups
) {
    public static JointStorage read(BinaryReader reader) throws IOException {
        return new JointStorage(
            reader.readShorts(reader.readInt()),
            reader.readShorts(reader.readInt()),
            reader.readShorts(reader.readInt()),
            reader.readObjects(reader.readInt(), LODRegion::read),
            reader.readObjects(reader.readInt(), JointGroup::read)
        );
    }
}
