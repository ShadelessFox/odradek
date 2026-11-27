package sh.adelessfox.odradek.game.ds2.ui.renderers;

import sh.adelessfox.odradek.game.ds2.game.DS2Game;
import sh.adelessfox.odradek.game.ds2.rtti.DS2;
import sh.adelessfox.odradek.game.ds2.rtti.data.HwBindingHandle;
import sh.adelessfox.odradek.rtti.TypeInfo;
import sh.adelessfox.odradek.ui.Renderer;
import sh.adelessfox.odradek.ui.components.StyledFragment;
import sh.adelessfox.odradek.ui.components.StyledText;

import java.util.Optional;
import java.util.OptionalInt;

public final class HwBindingHandleRenderer implements Renderer.OfObject<DS2.HwBindingHandle, DS2Game> {
    @Override
    public Optional<StyledText> styledText(TypeInfo info, DS2.HwBindingHandle object, DS2Game game) {
        var encoded = object.handle();
        if (encoded == 0L) {
            return Optional.of(StyledText.of("null"));
        }
        var decoded = HwBindingHandle.valueOf(encoded);
        var builder = StyledText.builder()
            .add(decoded.getClass().getSimpleName() + '[')
            .add("stageMask=").add(decoded.stageMask().toString(), StyledFragment.NAME);
        appendNumber(builder, "shaderInstanceSlot", decoded.shaderInstanceSlot());
        switch (decoded) {
            case HwBindingHandle.Parameter p -> {
                appendNumber(builder, "parameterGroupIndex", p.parameterGroupIndex());
                appendNumber(builder, "unitCount", p.unitCount());
                appendNumber(builder, "byteOffsetInGroup", p.byteOffsetInGroup());
                appendNumber(builder, "byteSize", p.byteSize());
            }
            case HwBindingHandle.SrtEntry e -> {
                appendOptionalNumber(builder, "constantGroupIndex", e.constantGroupIndex());
                appendOptionalNumber(builder, "textureGroupIndex", e.textureGroupIndex());
                appendOptionalNumber(builder, "samplerGroupIndex", e.samplerGroupIndex());
                appendOptionalNumber(builder, "dataBufferGroupIndex", e.dataBufferGroupIndex());
                appendOptionalNumber(builder, "rwTextureGroupIndex", e.rwTextureGroupIndex());
                appendOptionalNumber(builder, "rwDataBufferGroupIndex", e.rwDataBufferGroupIndex());
                appendOptionalNumber(builder, "rayTraceBvhGroupIndex", e.rayTraceBvhGroupIndex());
                appendNumber(builder, "bindingDataIndex", e.bindingDataIndex());
            }
        }
        return builder.add("]").build();
    }

    private static void appendNumber(StyledText.Builder builder, String name, int value) {
        builder.add(", ").add(name).add("=").add(String.valueOf(value), StyledFragment.NUMBER);
    }

    private static void appendOptionalNumber(StyledText.Builder builder, String name, OptionalInt value) {
        value.ifPresent(v -> appendNumber(builder, name, v));
    }
}
