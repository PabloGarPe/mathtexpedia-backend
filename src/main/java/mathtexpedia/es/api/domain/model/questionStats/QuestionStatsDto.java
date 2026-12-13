package mathtexpedia.es.api.domain.model.questionStats;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class QuestionStatsDto {

    @Schema(description = "Identificador interno de la pregunta", example = "5")
    private Long questionId;

    @Schema(description = "Texto de la pregunta")
    private String text;

    @Schema(description = "Posición de la pregunta en el cuestionario", example = "3")
    private int position;

    @Schema(description = "Respuestas contadas (solo el primer intento de cada usuario; las no respondidas no cuentan)", example = "42")
    private long totalAnswers;

    @Schema(description = "Porcentaje de acierto (0-100); null mientras haya menos respuestas que el mínimo para mostrarlo", example = "30.0", nullable = true)
    private Double successRate;

    @Schema(description = "Veces que se ha elegido cada opción, en el orden de la pregunta")
    private List<OptionStatsDto> options;
}
