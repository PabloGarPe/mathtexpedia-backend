package mathtexpedia.es.api.domain.model.studyPath;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * Sin anotaciones de validación a propósito: se valida en el servicio para responder diciendo qué campo falla.
 * {@code kind} llega como texto por lo mismo.
 */
@Data
public class SaveStudyPathStepDto {

    @Schema(allowableValues = {"PDF", "QUIZ", "TOOL", "CHEATSHEET", "SIMULATION"}, requiredMode = Schema.RequiredMode.REQUIRED)
    private String kind;

    @Schema(description = "Obligatorio en PDF y solo en PDF", nullable = true)
    private Long pdfId;

    @Schema(description = "Obligatorio en QUIZ y solo en QUIZ", nullable = true)
    private Long quizId;

    @Schema(description = "Obligatorio en TOOL y solo en TOOL. Máximo 80 caracteres: a-z, 0-9 y guiones", nullable = true)
    private String toolSlug;

    @Schema(description = "Obligatorio en CHEATSHEET y solo en CHEATSHEET. La chuleta debe ser de la asignatura y, si es de un tema, "
            + "de ese mismo tema", nullable = true)
    private Long cheatSheetId;

    @Schema(description = "Obligatorio en SIMULATION y solo en SIMULATION (solo en el cierre): de 10 a 50", nullable = true)
    private Integer questionCount;

    @Schema(description = "Solo en SIMULATION: de 1 a 180 minutos. Nulo = sin límite de tiempo", nullable = true)
    private Integer timeLimitMinutes;

    @Schema(description = "Máximo 140 caracteres", nullable = true)
    private String note;

    @Schema(description = "Por defecto false", nullable = true)
    private Boolean optional;

    @Schema(description = "Solo en QUIZ y SIMULATION: de 0 a 10 en pasos de 0,5", nullable = true)
    private Double minScore;
}
