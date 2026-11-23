package sh.adelessfox.odradek.rtti.data;

import sh.adelessfox.odradek.rtti.factory.TypeFactory;
import wtf.reversed.toolbox.io.BinaryReader;

import java.io.IOException;

public interface ExtraBinaryDataHolder {
    default void deserialize(BinaryReader reader, TypeFactory factory) throws IOException {
        throw new UnsupportedOperationException(
            "Missing callback for '"
            + getClass().getInterfaces()[0].getSimpleName()
            + "' required to read extra data at position " + reader.position());
    }
}
