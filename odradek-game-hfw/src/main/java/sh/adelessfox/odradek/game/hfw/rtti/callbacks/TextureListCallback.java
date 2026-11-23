package sh.adelessfox.odradek.game.hfw.rtti.callbacks;

import sh.adelessfox.odradek.game.hfw.rtti.HFW;
import sh.adelessfox.odradek.rtti.data.ExtraBinaryDataCallback;
import sh.adelessfox.odradek.rtti.factory.TypeFactory;
import wtf.reversed.toolbox.io.BinaryReader;

import java.io.IOException;

public class TextureListCallback implements ExtraBinaryDataCallback<HFW.TextureList> {
    @Override
    public void deserialize(BinaryReader reader, TypeFactory factory, HFW.TextureList object) throws IOException {
        object.entries(reader.readObjects(reader.readInt(), r -> readEntry(r, factory)));
    }

    static HFW.TextureListEntryInfo readEntry(BinaryReader reader, TypeFactory factory) throws IOException {
        var entry = factory.newInstance(HFW.TextureListEntryInfo.class);
        entry.streamingOffset(reader.readInt());
        entry.streamingLength(reader.readInt());
        entry.texture(TextureCallback.read(reader, factory));
        return entry;
    }
}
