package mathtexpedia.es.api.domain.model.questionStats;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class OptionStatsDto {

    @Schema(description = "Identificador interno de la opción", example = "12")
    private Long optionId;

    @Schema(description = "Texto de la opción")
    private String text;

    @Schema(description = "Indica si la opción es la correcta", example = "false")
    private boolean isCorrect;

    @Schema(description = "Veces que se ha elegido la opción en el primer intento de cada usuario", example = "7")
    private long picks;

    @Schema(description = "Porcentaje de las respuestas de la pregunta que eligieron esta opción; null si la pregunta aún no tiene respuestas suficientes", example = "35.0", nullable = true)
    private Double percentage;
}
