package mathtexpedia.es.api.presentation;

import mathtexpedia.es.api.domain.exception.*;
import mathtexpedia.es.api.domain.model.access.AccessErrorDto;
import mathtexpedia.es.api.domain.model.error.FieldErrorDto;
import mathtexpedia.es.api.domain.security.UserProfile;
import mathtexpedia.es.api.domain.security.UserRole;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.event.Level;
import org.springframework.beans.propertyeditors.CustomDateEditor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import java.text.SimpleDateFormat;

public class GenericController {

    protected final Logger logger = LoggerFactory.getLogger(getClass());

    @InitBinder
    public void initBinder(WebDataBinder binder) {
        binder.registerCustomEditor(java.util.Date.class,
                new CustomDateEditor(new SimpleDateFormat("dd/MM/yyyy"), true));
    }

    protected void logErrorAndHttpResponse(Exception e, String httpCode, Level level) {

        String message = "Converting " + e.getClass().getName() + " into " + httpCode + " HTTP Code";

        switch (level) {
            case DEBUG:
                logger.debug(message, e);
                break;

            case ERROR:
                logger.error(message, e);
                break;

            case INFO:
                logger.info(message, e);
                break;

            case TRACE:
                logger.trace(message, e);
                break;

            case WARN:
                logger.warn(message, e);
                break;

            default:
                logger.error(message, e);
                break;
        }
    }

    protected boolean isAdmin(UserProfile user) {
        return user != null && UserRole.ADMIN.equals(user.getRole());
    }

    public void checkIfAdmin(UserProfile user) throws MathtexpediaUnauthorizedException {
        if (!user.getRole().equals(UserRole.ADMIN))
            throw new MathtexpediaUnauthorizedException("Not an administrator");
    }

    @ExceptionHandler(PortBadRequestException.class)
    protected ResponseEntity<Object> handlePortBadRequestException(PortBadRequestException e) {
        logErrorAndHttpResponse(e, "400", Level.ERROR);

        return new ResponseEntity<>(new HttpHeaders(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(PortConflictException.class)
    protected ResponseEntity<Object> handlePortConflictException(PortConflictException e) {
        logErrorAndHttpResponse(e, "409", Level.ERROR);

        return new ResponseEntity<>(new HttpHeaders(), HttpStatus.CONFLICT);
    }

    @ExceptionHandler(PortActionNotPerformedException.class)
    protected ResponseEntity<Object> handlePortActionNotPerformedException(PortActionNotPerformedException e) {
        logErrorAndHttpResponse(e, "500", Level.ERROR);

        return new ResponseEntity<>(new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @ExceptionHandler(MathtexpediaUnauthorizedException.class)
    protected ResponseEntity<Object> handleMathtexpediaUnauthorizedException(MathtexpediaUnauthorizedException e) {
        logErrorAndHttpResponse(e, "401", Level.ERROR);

        return new ResponseEntity<>(new HttpHeaders(), HttpStatus.UNAUTHORIZED);
    }

    @ExceptionHandler(MathtexpediaForbiddenException.class)
    protected ResponseEntity<Object> handleMathtexpediaForbiddenException(MathtexpediaForbiddenException e) {
        logErrorAndHttpResponse(e, "403", Level.ERROR);

        return new ResponseEntity<>(new HttpHeaders(), HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(MathtexpediaPlanRequiredException.class)
    protected ResponseEntity<AccessErrorDto> handleMathtexpediaPlanRequiredException(MathtexpediaPlanRequiredException e) {
        logErrorAndHttpResponse(e, "403", Level.INFO);

        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new AccessErrorDto(MathtexpediaPlanRequiredException.CODE));
    }

    @ExceptionHandler(MathtexpediaNotFoundException.class)
    protected ResponseEntity<Object> handleMathtexpediaNotFoundException(MathtexpediaNotFoundException e) {
        logErrorAndHttpResponse(e, "404", Level.ERROR);

        return new ResponseEntity<>(new HttpHeaders(), HttpStatus.NOT_FOUND);
    }

    /** Más específica que {@link MathtexpediaInvalidException}: el 400 lleva un cuerpo que dice qué campo falla. */
    @ExceptionHandler(MathtexpediaInvalidFieldException.class)
    protected ResponseEntity<FieldErrorDto> handleMathtexpediaInvalidFieldException(MathtexpediaInvalidFieldException e) {
        logErrorAndHttpResponse(e, "400", Level.WARN);

        return ResponseEntity.badRequest().body(new FieldErrorDto(e.getField(), e.getDetail()));
    }

    @ExceptionHandler(MathtexpediaInvalidException.class)
    protected ResponseEntity<Object> handleMathtexpediaInvalidException(MathtexpediaInvalidException e) {
        logErrorAndHttpResponse(e, "400", Level.ERROR);

        return new ResponseEntity<>(new HttpHeaders(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(MathtexpediaConflictException.class)
    protected ResponseEntity<Object> handleMathtexpediaConflictException(MathtexpediaConflictException e) {
        logErrorAndHttpResponse(e, "409", Level.ERROR);

        return new ResponseEntity<>(new HttpHeaders(), HttpStatus.CONFLICT);
    }

    @ExceptionHandler(MathtexpediaTooManyRequestsException.class)
    protected ResponseEntity<Object> handleMathtexpediaTooManyRequestsException(MathtexpediaTooManyRequestsException e) {
        logErrorAndHttpResponse(e, "429", Level.WARN);

        return new ResponseEntity<>(new HttpHeaders(), HttpStatus.TOO_MANY_REQUESTS);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    protected ResponseEntity<Object> handleMethodArgumentNotValidException(MethodArgumentNotValidException e) {
        logErrorAndHttpResponse(e, "400", Level.ERROR);

        return new ResponseEntity<>(new HttpHeaders(), HttpStatus.BAD_REQUEST);
    }

    /** Cuerpo JSON ilegible o con valores inválidos (p. ej. un enum desconocido): es un error del cliente, no del servidor. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    protected ResponseEntity<Object> handleHttpMessageNotReadableException(HttpMessageNotReadableException e) {
        logErrorAndHttpResponse(e, "400", Level.WARN);

        return new ResponseEntity<>(new HttpHeaders(), HttpStatus.BAD_REQUEST);
    }

    /** Parámetro de la URL con un valor que no encaja (p. ej. un enum desconocido o un id no numérico): error del cliente. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    protected ResponseEntity<Object> handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException e) {
        logErrorAndHttpResponse(e, "400", Level.WARN);

        return new ResponseEntity<>(new HttpHeaders(), HttpStatus.BAD_REQUEST);
    }

    /** Falta un parámetro obligatorio de la URL: error del cliente. */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    protected ResponseEntity<Object> handleMissingServletRequestParameterException(MissingServletRequestParameterException e) {
        logErrorAndHttpResponse(e, "400", Level.WARN);

        return new ResponseEntity<>(new HttpHeaders(), HttpStatus.BAD_REQUEST);
    }

    /** Falta una parte obligatoria de una petición multipart (p. ej. el fichero): error del cliente. */
    @ExceptionHandler(MissingServletRequestPartException.class)
    protected ResponseEntity<Object> handleMissingServletRequestPartException(MissingServletRequestPartException e) {
        logErrorAndHttpResponse(e, "400", Level.WARN);

        return new ResponseEntity<>(new HttpHeaders(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException e) {
        logErrorAndHttpResponse(e, "413", Level.WARN);

        return new ResponseEntity<>(new HttpHeaders(), HttpStatus.PAYLOAD_TOO_LARGE);
    }

    @ExceptionHandler(Exception.class)
    protected ResponseEntity<Object> handleException(Exception e) {
        logErrorAndHttpResponse(e, "500", Level.ERROR);

        return new ResponseEntity<>(new HttpHeaders(), HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
