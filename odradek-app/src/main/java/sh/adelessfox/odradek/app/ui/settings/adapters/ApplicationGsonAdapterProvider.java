package sh.adelessfox.odradek.app.ui.settings.adapters;

import com.google.gson.GsonBuilder;
import sh.adelessfox.odradek.game.decima.ObjectId;
import sh.adelessfox.odradek.serialization.CodecPayload;
import sh.adelessfox.odradek.settings.gson.GsonAdapterProvider;

import java.nio.file.Path;
import java.util.OptionalInt;

public final class ApplicationGsonAdapterProvider implements GsonAdapterProvider {
    @Override
    public void configure(GsonBuilder builder) {
        builder.registerTypeAdapterFactory(new OptionalAdapterFactory());
        builder.registerTypeHierarchyAdapter(Path.class, new PathTypeAdapter().nullSafe());
        builder.registerTypeAdapter(OptionalInt.class, new OptionalIntTypeAdapter());
        builder.registerTypeAdapter(ObjectId.class, new ObjectIdTypeAdapter().nullSafe());
        builder.registerTypeAdapter(CodecPayload.class, new CodecPayloadTypeAdapter());
    }

    @Override
    public int order() {
        return 0;
    }
}
