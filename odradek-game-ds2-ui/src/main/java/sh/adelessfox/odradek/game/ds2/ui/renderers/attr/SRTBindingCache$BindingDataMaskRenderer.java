package sh.adelessfox.odradek.game.ds2.ui.renderers.attr;

import sh.adelessfox.odradek.game.ds2.game.DS2Game;
import sh.adelessfox.odradek.game.ds2.rtti.DS2;
import sh.adelessfox.odradek.rtti.ClassAttrInfo;
import sh.adelessfox.odradek.rtti.ClassTypeInfo;
import sh.adelessfox.odradek.rtti.TypeInfo;
import sh.adelessfox.odradek.ui.Renderer;
import sh.adelessfox.odradek.ui.components.StyledFragment;
import sh.adelessfox.odradek.ui.components.StyledText;

import java.util.Optional;

public final class SRTBindingCache$BindingDataMaskRenderer implements Renderer.OfAttribute<DS2.SRTBindingCache, DS2Game> {
    @Override
    public Optional<StyledText> styledText(TypeInfo info, DS2.SRTBindingCache object, DS2Game game) {
        var mask = Short.toUnsignedInt(object.bindingDataMask());
        var builder = StyledText.builder(", ", "[", "]");
        for (var bindingDataType : DS2.ESRTBindingDataType.values()) {
            if ((mask & (1 << bindingDataType.value())) != 0) {
                builder.add(bindingDataType.name(), StyledFragment.NAME);
            }
        }
        return builder.build();
    }

    @Override
    public boolean supports(ClassTypeInfo info, ClassAttrInfo attr) {
        return info.name().equals("SRTBindingCache") && attr.name().equals("BindingDataMask");
    }
}
