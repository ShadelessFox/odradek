package sh.adelessfox.odradek.app.ui.settings;

import sh.adelessfox.odradek.serialization.Codec;
import sh.adelessfox.odradek.serialization.CodecOps;
import sh.adelessfox.odradek.ui.editors.stack.EditorStackPath;

import java.util.Map;

final class FocusTargetCodec implements Codec<ApplicationSettings.FocusTarget> {
    @Override
    public <V> V encode(ApplicationSettings.FocusTarget input, CodecOps<V> ops) {
        return switch (input) {
            case ApplicationSettings.FocusTarget.Tool(var id) -> ops.createMap(Map.of("tool", ops.create(id)));
            case ApplicationSettings.FocusTarget.Editor(var path) ->
                ops.createMap(Map.of("editor", EditorStackPath.CODEC.encode(path, ops)));
        };
    }

    @Override
    public <V> ApplicationSettings.FocusTarget decode(V input, CodecOps<V> ops) {
        var map = ops.getMap(input);
        if (map.containsKey("tool")) {
            return new ApplicationSettings.FocusTarget.Tool(ops.getString(map.get("tool")));
        } else {
            return new ApplicationSettings.FocusTarget.Editor(EditorStackPath.CODEC.decode(map.get("editor"), ops));
        }
    }
}
