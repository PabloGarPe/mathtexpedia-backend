package mathtexpedia.es.api.domain.model.simulation;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import mathtexpedia.es.api.domain.model.question.QuestionForAttemptDto;

import java.time.Instant;
import java.util.List;

@Data
@AllArgsConstructor
@Schema(description = "Simulacro recién creado: preguntas sin respuestas correctas ni explicaciones, como GET /quiz/{id}/attempt")
public class SimulationStartDto {

    @Schema(description = "Identificador del simulacro; hay que mandarlo en la entrega", example = "17")
    private Long simulationId;

    @Schema(description = "Asignatura del simulacro", example = "22")
    private Long subjectId;

    @Schema(description = "Cuándo empezó (el reloj del servidor)")
    private Instant startedAt;

    @Schema(description = "Tiempo máximo en minutos. Nulo = sin límite", nullable = true)
    private Integer timeLimitMinutes;

    @Schema(description = "Cuándo caduca. Nulo = sin límite. Una entrega posterior (con 30 s de margen) se corrige igual pero con 'outOfTime': true", nullable = true)
    private Instant expiresAt;

    @Schema(description = "Preguntas servidas, mezcladas")
    private List<QuestionForAttemptDto> questions;
}
