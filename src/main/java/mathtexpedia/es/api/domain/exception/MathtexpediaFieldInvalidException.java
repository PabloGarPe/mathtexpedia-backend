package mathtexpedia.es.api.domain.exception;

/** Un 400 que dice en el cuerpo qué campo falla. */
public class MathtexpediaFieldInvalidException extends MathtexpediaInvalidException {

    private final String field;

    public MathtexpediaFieldInvalidException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
