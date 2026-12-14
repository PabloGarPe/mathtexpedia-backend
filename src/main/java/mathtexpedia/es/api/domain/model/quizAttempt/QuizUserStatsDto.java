package mathtexpedia.es.api.domain.model.quizAttempt;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.Instant;

/** Estadísticas del usuario autenticado en un cuestionario: las de {@link QuizAttemptStatsDto} más el id y la fecha del último intento. */
@Data
@EqualsAndHashCode(callSuper = true)
public class QuizUserStatsDto extends QuizAttemptStatsDto {

    @Schema(description = "Id del cuestionario", example = "58")
    private long quizId;

    @Schema(description = "Fecha del último intento (ISO-8601, UTC)", example = "2026-12-01T10:12:00Z")
    private Instant lastAttemptAt;
}
