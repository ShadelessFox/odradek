package sh.adelessfox.odradek.game.ds2.ui.renderers.attr;

import sh.adelessfox.odradek.game.ds2.game.DS2Game;
import sh.adelessfox.odradek.game.ds2.rtti.DS2;
import sh.adelessfox.odradek.game.ds2.rtti.data.TextureBindingPacking;
import sh.adelessfox.odradek.rtti.ClassAttrInfo;
import sh.adelessfox.odradek.rtti.ClassTypeInfo;
import sh.adelessfox.odradek.rtti.TypeInfo;
import sh.adelessfox.odradek.ui.Renderer;
import sh.adelessfox.odradek.ui.components.StyledFragment;
import sh.adelessfox.odradek.ui.components.StyledText;

import java.util.Optional;

public final class ShaderTextureBinding$PackedDataRenderer implements Renderer.OfAttribute<DS2.ShaderTextureBinding, DS2Game> {
    @Override
    public Optional<StyledText> styledText(TypeInfo info, DS2.ShaderTextureBinding object, DS2Game game) {
        var builder = StyledText.builder();
        switch (TextureBindingPacking.decode(object.packedData())) {
            case TextureBindingPacking.Empty _ -> builder.add("Empty[");
            case TextureBindingPacking.Texture(var channel) -> builder
                .add("Texture[channel=").add(channel.toString(), StyledFragment.NAME);
            case TextureBindingPacking.TextureSet(var type) -> builder
                .add("TextureSet[type=").add(type.toString(), StyledFragment.NAME);
            case TextureBindingPacking.TextureList(var channel) -> builder
                .add("TextureList[channel=").add(channel.toString(), StyledFragment.NAME);
        }
        return builder.add("]").build();
    }

    @Override
    public boolean supports(ClassTypeInfo info, ClassAttrInfo attr) {
        return info.isAssignableTo("ShaderTextureBinding") && attr.name().equals("PackedData");
    }
}
