package mathtexpedia.es.api.domain.exception;

/** El recurso es {@code PREMIUM} y el usuario no tiene plan. Es un 403 con un código que el frontend puede distinguir. */
public class MathtexpediaPlanRequiredException extends MathtexpediaForbiddenException {

    public static final String CODE = "PLAN_REQUIRED";

    public MathtexpediaPlanRequiredException(String message) {
        super(message);
    }
}
