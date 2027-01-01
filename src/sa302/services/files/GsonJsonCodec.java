package sa302.services.files;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.lang.reflect.Type;

/**
 * Adapter (Design II): makes the Gson library (the adaptee) usable through {@link JsonCodec}.
 * Gson is the JSON library the Phase II specification allows for save files. This is the only
 * class that imports Gson.
 */
public final class GsonJsonCodec implements JsonCodec {
    private final Gson gson = new GsonBuilder().setPrettyPrinting().serializeNulls().create();

    @Override
    public String toJson(Object value) {
        return gson.toJson(value);
    }

    @Override
    public <T> T fromJson(String json, Type type) {
        try {
            return gson.fromJson(json, type);
        } catch (JsonParseException e) {
            throw new JsonException("Not valid JSON for " + type.getTypeName(), e);
        }
    }
}
