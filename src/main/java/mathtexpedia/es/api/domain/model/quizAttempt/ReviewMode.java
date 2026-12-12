package mathtexpedia.es.api.domain.model.quizAttempt;

/** Criterio con el que se eligen las preguntas de un repaso de fallos. */
public enum ReviewMode {

    /** Las preguntas que más veces ha fallado el usuario primero (a igualdad, las falladas más recientemente). */
    MOST_FAILED,

    /** Preguntas que el usuario ha fallado alguna vez, en orden aleatorio. */
    ANY_FAILED
}
