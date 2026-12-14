package mathtexpedia.es.api.domain.model.simulation;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
@AllArgsConstructor
@Schema(description = "Simulacro entregado, para el historial")
public class SimulationSummaryDto {

    private Long simulationId;
    private Long subjectId;
    private String subjectName;

    @Schema(description = "Cuándo empezó")
    private Instant startedAt;

    @Schema(description = "Cuándo se entregó")
    private Instant submittedAt;

    @Schema(description = "Nota sobre 10", example = "7.5")
    private double score;

    private int totalQuestions;
    private int correctAnswers;
    private int incorrectAnswers;
    private int unansweredQuestions;

    @Schema(description = "Tiempo máximo en minutos. Nulo = sin límite", nullable = true)
    private Integer timeLimitMinutes;

    private boolean outOfTime;

    @Schema(description = "Aciertos por tema")
    private List<SimulationTopicResultDto> topics;
}
