package sh.adelessfox.odradek.game.hfw.middleware.jolt.physics.collision;

import sh.adelessfox.odradek.game.hfw.middleware.jolt.JoltUtils;
import wtf.reversed.toolbox.collect.Bytes;
import wtf.reversed.toolbox.io.BinaryReader;

import java.io.IOException;

public class GroupFilterTable extends GroupFilter {
    public int numSubGroups;
    public Bytes table;

    @Override
    public void restoreBinaryState(BinaryReader reader) throws IOException {
        super.restoreBinaryState(reader);

        numSubGroups = reader.readInt();
        table = JoltUtils.readBytes(reader);
    }
}
