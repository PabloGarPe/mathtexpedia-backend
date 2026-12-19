package mathtexpedia.es.api.domain.model.simulation;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import mathtexpedia.es.api.domain.model.attemptAnswer.AttemptAnswerResultDto;

import java.time.Instant;
import java.util.List;

@Data
@AllArgsConstructor
@Schema(description = "Simulacro corregido")
public class SimulationResultDto {

    @Schema(description = "Identificador del simulacro")
    private Long simulationId;

    @Schema(description = "Nota sobre 10, con la misma fórmula que los cuestionarios (cada fallo resta 1/(opciones-1) de acierto; nunca baja de 0)", example = "7.5")
    private double score;

    private int totalQuestions;
    private int correctAnswers;
    private int incorrectAnswers;
    private int unansweredQuestions;

    @Schema(description = "Porcentaje de aciertos", example = "75.0")
    private double percentage;

    @Schema(description = "true si se entregó después de 'expiresAt' (más 30 s de margen). Se corrige igual")
    private boolean outOfTime;

    @Schema(description = "Cuándo caducaba. Nulo si no tenía límite", nullable = true)
    private Instant expiresAt;

    private Instant submittedAt;

    @Schema(description = "Aciertos por tema")
    private List<SimulationTopicResultDto> topics;

    @Schema(description = "Corrección de cada pregunta, con su explicación y el porcentaje de acierto global ('successRate'), si lo hay")
    private List<AttemptAnswerResultDto> answers;
}
