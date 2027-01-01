package sa302.services.files;

import java.lang.reflect.Type;

/**
 * Target interface of the Adapter pattern (Design II). The game's file code needs only these two
 * operations to turn objects into JSON text and back. A JSON library is plugged in through an
 * adapter such as {@link GsonJsonCodec}, so no other class depends on the library and it can be
 * replaced (for example by Jackson) by writing one more adapter.
 */
public interface JsonCodec {
    /** The value as JSON text. */
    String toJson(Object value);

    /**
     * Reads JSON text as the given type, which may be generic (see SaveGameRepository).
     *
     * @throws JsonException if the text is not valid JSON for this type
     */
    <T> T fromJson(String json, Type type);
}
