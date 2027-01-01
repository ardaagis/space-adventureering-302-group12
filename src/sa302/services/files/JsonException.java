package sa302.services.files;

/** JSON text could not be read. Adapters turn their library's own errors into this one. */
public class JsonException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public JsonException(String message, Throwable cause) {
        super(message, cause);
    }
}
