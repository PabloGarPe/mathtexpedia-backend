package mathtexpedia.es.api.persistence.quizAttempt;

import java.time.Instant;

/** Mejor nota (sobre 10) de un usuario en un cuestionario y cuándo fue su último intento. */
public record QuizBestScore(long quizId, double bestScore, Instant lastAttemptAt) {
}
