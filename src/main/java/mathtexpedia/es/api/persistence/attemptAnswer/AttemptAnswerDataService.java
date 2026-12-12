package mathtexpedia.es.api.persistence.attemptAnswer;


import java.util.List;

public interface AttemptAnswerDataService {

    List<AttemptAnswer> getAttemptAnswersByAttempt(long attemptId);

    AttemptAnswer saveAttempt(AttemptAnswer attempt);

    /**
     * Ids de las preguntas que el usuario ha respondido mal alguna vez (las no respondidas no cuentan como fallo), de
     * las que más ha fallado a las que menos y, a igualdad, las falladas más recientemente primero. Solo incluye
     * preguntas de cuestionarios visibles. Si {@code subjectId} no es nulo, solo las de esa asignatura.
     */
    List<Long> getFailedQuestionIds(long userId, Long subjectId);

    /** Borra las respuestas de todos los intentos de un cuestionario. */
    void deleteByQuizId(long quizId);
}
