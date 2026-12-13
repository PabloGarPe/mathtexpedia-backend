package mathtexpedia.es.api.persistence.questionStats;

import java.util.Collection;
import java.util.List;

public interface QuestionStatsDataService {

    /** Suma una elección a la opción de la pregunta, de forma atómica (crea el contador si no existe). */
    void recordPick(long questionId, long optionId);

    /** Respuestas totales y acertadas de cada pregunta que tenga alguna; las que no tienen estadísticas no aparecen. */
    List<QuestionAnswerTotals> getTotals(Collection<Long> questionIds);

    /** Contadores por opción de todas las preguntas de un cuestionario. */
    List<QuestionOptionStats> getByQuizId(long quizId);

    void deleteByQuestionId(long questionId);

    void deleteByOptionId(long optionId);

    void deleteByQuizId(long quizId);
}
