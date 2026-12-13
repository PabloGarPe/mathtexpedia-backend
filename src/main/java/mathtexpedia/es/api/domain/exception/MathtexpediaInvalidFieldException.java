package mathtexpedia.es.api.domain.exception;

/** Petición inválida por un campo concreto: a diferencia de {@link MathtexpediaInvalidException}, el 400 lleva un cuerpo que lo dice. */
public class MathtexpediaInvalidFieldException extends MathtexpediaInvalidException {

    private final String field;
    private final String detail;

    public MathtexpediaInvalidFieldException(String field, String message) {
        super(field + ": " + message);
        this.field = field;
        this.detail = message;
    }

    public String getField() {
        return field;
    }

    public String getDetail() {
        return detail;
    }
}
