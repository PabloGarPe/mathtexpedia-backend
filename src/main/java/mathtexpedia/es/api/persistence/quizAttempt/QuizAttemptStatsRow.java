package mathtexpedia.es.api.persistence.quizAttempt;

import java.time.Instant;

/** Agregados de los intentos de un usuario en un cuestionario, con la fecha del último. Mismos datos que {@link QuizAttemptStats}. */
public record QuizAttemptStatsRow(Long quizId, Long totalAttempts, Long completedAttempts, Long totalCorrectAnswers,
                                  Long totalQuestionsAnswered, Double averageScore, Double bestScore, Instant lastAttemptAt) {
}
