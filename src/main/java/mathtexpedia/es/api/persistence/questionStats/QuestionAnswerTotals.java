package mathtexpedia.es.api.persistence.questionStats;

/** Respuestas totales y acertadas de una pregunta (primer intento de cada usuario). */
public record QuestionAnswerTotals(long questionId, long totalAnswers, long correctAnswers) {
}
