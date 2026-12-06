package sh.adelessfox.odradek.app.ui.settings.adapters;

import com.google.gson.*;
import sh.adelessfox.odradek.serialization.CodecPayload;
import sh.adelessfox.odradek.serialization.json.JsonOps;

import java.lang.reflect.Type;

public final class CodecPayloadTypeAdapter
    implements JsonSerializer<CodecPayload<?>>, JsonDeserializer<CodecPayload<?>> {

    @Override
    public CodecPayload<?> deserialize(
        JsonElement json,
        Type typeOfT,
        JsonDeserializationContext context
    ) throws JsonParseException {
        return JsonOps.INSTANCE.wrap(json);
    }

    @Override
    public JsonElement serialize(CodecPayload<?> src, Type typeOfSrc, JsonSerializationContext context) {
        return JsonOps.INSTANCE.unwrap(src.convertTo(JsonOps.INSTANCE));
    }
}
