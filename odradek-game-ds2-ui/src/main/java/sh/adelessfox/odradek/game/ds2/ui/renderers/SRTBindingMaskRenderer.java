package sh.adelessfox.odradek.game.ds2.ui.renderers;

import sh.adelessfox.odradek.game.ds2.game.DS2Game;
import sh.adelessfox.odradek.game.ds2.rtti.DS2;
import sh.adelessfox.odradek.rtti.TypeInfo;
import sh.adelessfox.odradek.ui.Renderer;
import sh.adelessfox.odradek.ui.components.StyledFragment;
import sh.adelessfox.odradek.ui.components.StyledText;

import java.util.Optional;

public final class SRTBindingMaskRenderer implements Renderer.OfObject<DS2.SRTBindingMask, DS2Game> {
    @Override
    public Optional<StyledText> styledText(TypeInfo info, DS2.SRTBindingMask object, DS2Game game) {
        var values = DS2.ESRTEntryType.values();
        var builder = StyledText.builder(", ", "[", "]");
        for (int i = 0; i < Long.SIZE * object.mask().length(); i++) {
            var mask = object.mask().get(i / Long.SIZE);
            if ((mask & 1L << i % Long.SIZE) != 0) {
                builder.add(values[i].name(), StyledFragment.NAME);
            }
        }
        return builder.build();
    }
}
