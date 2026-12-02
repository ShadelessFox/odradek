package sh.adelessfox.odradek.game.ds2.ui.renderers;

import sh.adelessfox.odradek.game.ds2.game.DS2Game;
import sh.adelessfox.odradek.game.ds2.rtti.DS2;
import sh.adelessfox.odradek.game.ds2.rtti.data.ProgramParameterFlags;
import sh.adelessfox.odradek.rtti.TypeInfo;
import sh.adelessfox.odradek.ui.Renderer;
import sh.adelessfox.odradek.ui.components.StyledFragment;
import sh.adelessfox.odradek.ui.components.StyledText;

import java.util.Optional;

public final class ParameterDefaultHandleRenderer implements Renderer.OfObject<DS2.ParameterDefaultHandle, DS2Game> {
    @Override
    public Optional<StyledText> styledText(TypeInfo info, DS2.ParameterDefaultHandle object, DS2Game game) {
        var flags = ProgramParameterFlags.decode(object.flagsAndIndex());

        return StyledText.builder()
            .add("storage=").add(flags.storage().toString(), StyledFragment.NAME)
            .add(", default=").add(flags.defaultValue().toString(), StyledFragment.NAME)
            .add(", resetAfterEvaluate=").add(String.valueOf(flags.resetAfterEvaluate()), StyledFragment.NAME)
            .build();
    }
}
