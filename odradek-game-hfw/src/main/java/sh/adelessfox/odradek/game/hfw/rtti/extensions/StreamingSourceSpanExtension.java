package sh.adelessfox.odradek.game.hfw.rtti.extensions;

import sh.adelessfox.odradek.game.hfw.rtti.HFW;

public interface StreamingSourceSpanExtension {
    default int fileIndex() {
        var span = (HFW.StreamingSourceSpan) this;
        return span.fileIndexAndIsPatch() & 0x7fffffff;
    }

    default boolean isPatch() {
        var span = (HFW.StreamingSourceSpan) this;
        return (span.fileIndexAndIsPatch() & 0x80000000) != 0;
    }
}
