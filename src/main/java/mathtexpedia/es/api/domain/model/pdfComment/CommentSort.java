package mathtexpedia.es.api.domain.model.pdfComment;

import java.util.Locale;

/** Orden de los comentarios raíz de un PDF. Las respuestas siempre van en orden cronológico. */
public enum CommentSort {
    /** Más útiles primero: me gusta, luego respuestas publicadas, luego más recientes e id. */
    TOP,
    /** Más recientes primero, por fecha de publicación. Es el orden por defecto. */
    RECENT;

    /** Acepta mayúsculas o minúsculas ('top', 'recent'); nulo o vacío es {@link #RECENT}. Cualquier otro valor lanza {@link IllegalArgumentException}. */
    public static CommentSort parse(String value) {
        if (value == null || value.isBlank())
            return RECENT;
        return valueOf(value.strip().toUpperCase(Locale.ROOT));
    }
}
