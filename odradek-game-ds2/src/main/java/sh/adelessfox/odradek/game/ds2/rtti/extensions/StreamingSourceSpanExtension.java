package sh.adelessfox.odradek.game.ds2.rtti.extensions;

import sh.adelessfox.odradek.game.ds2.rtti.DS2;

public interface StreamingSourceSpanExtension {
    default int fileIndex() {
        var span = (DS2.StreamingSourceSpan) this;
        return span.fileIndexAndIsPatch() & 0x7fffffff;
    }

    default boolean isPatch() {
        var span = (DS2.StreamingSourceSpan) this;
        return (span.fileIndexAndIsPatch() & 0x80000000) != 0;
    }
}
