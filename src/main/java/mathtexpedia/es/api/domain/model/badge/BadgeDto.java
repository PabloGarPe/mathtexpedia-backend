package mathtexpedia.es.api.domain.model.badge;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Instant;

@Data
@AllArgsConstructor
public class BadgeDto {

    @Schema(description = "Código estable de la insignia; el front lo usa para elegir icono y texto", example = "QUIZZES_COMPLETED_10")
    private Badge code;

    @Schema(description = "Qué se cuenta para conseguirla", example = "QUIZZES_COMPLETED")
    private BadgeMetric metric;

    @Schema(description = "Valor de la métrica que hay que alcanzar", example = "10")
    private long threshold;

    @Schema(description = "Puntos de nivel que da al conseguirla", example = "25")
    private int points;

    @Schema(description = "Valor actual de la métrica del usuario, sin tope (puede superar el umbral)", example = "7")
    private long current;

    @Schema(description = "Si el usuario ya la tiene")
    private boolean unlocked;

    @Schema(description = "Cuándo se detectó que la conseguía; nulo si no la tiene. Las que cumplían los requisitos antes de existir el sistema llevan la fecha de la primera consulta", nullable = true)
    private Instant unlockedAt;
}
