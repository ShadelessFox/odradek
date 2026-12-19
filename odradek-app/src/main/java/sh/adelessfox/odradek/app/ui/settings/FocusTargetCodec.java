package sh.adelessfox.odradek.app.ui.settings;

import sh.adelessfox.odradek.serialization.Codec;
import sh.adelessfox.odradek.serialization.Value;
import sh.adelessfox.odradek.ui.editors.stack.EditorStackPath;

import java.util.Map;

final class FocusTargetCodec implements Codec<ApplicationSettings.FocusTarget> {
    @Override
    public Value encode(ApplicationSettings.FocusTarget input) {
        return switch (input) {
            case ApplicationSettings.FocusTarget.Tool(var id) -> new Value.Obj(Map.of("tool", Value.of(id)));
            case ApplicationSettings.FocusTarget.Editor(var path) ->
                new Value.Obj(Map.of("editor", EditorStackPath.CODEC.encode(path)));
        };
    }

    @Override
    public ApplicationSettings.FocusTarget decode(Value input) {
        var map = input.asMap();
        if (map.containsKey("tool")) {
            return new ApplicationSettings.FocusTarget.Tool(map.get("tool").asString());
        } else {
            return new ApplicationSettings.FocusTarget.Editor(EditorStackPath.CODEC.decode(map.get("editor")));
        }
    }
}
