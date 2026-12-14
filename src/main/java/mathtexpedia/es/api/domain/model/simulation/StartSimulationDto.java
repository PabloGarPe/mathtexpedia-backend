package mathtexpedia.es.api.domain.model.simulation;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/** Sin anotaciones de validación a propósito: el servicio valida y responde 400 con { field, message }. */
@Data
@Schema(description = "Petición para empezar un simulacro de examen")
public class StartSimulationDto {

    @Schema(description = "Asignatura del simulacro (obligatoria)", example = "22")
    private Long subjectId;

    @Schema(description = "Temas de los que salen las preguntas. Nulo o vacío = todos los de la asignatura (y los cuestionarios sin tema). "
            + "Cada uno debe ser de la asignatura", example = "[105, 106]", nullable = true)
    private List<Long> subjectUnitIds;

    @Schema(description = "Número de preguntas (de 10 a 50)", example = "20")
    private Integer questionCount;

    @Schema(description = "Tiempo máximo en minutos (de 1 a 180). Nulo = sin límite: 'expiresAt' es nulo y nunca queda fuera de tiempo",
            example = "30", nullable = true)
    private Integer timeLimitMinutes;
}
