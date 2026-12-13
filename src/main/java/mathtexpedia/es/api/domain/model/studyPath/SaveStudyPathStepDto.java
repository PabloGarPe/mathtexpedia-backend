package mathtexpedia.es.api.domain.model.studyPath;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * Sin anotaciones de validación a propósito: se valida en el servicio para responder diciendo qué campo falla.
 * {@code kind} llega como texto por lo mismo.
 */
@Data
public class SaveStudyPathStepDto {

    @Schema(allowableValues = {"PDF", "QUIZ", "TOOL"}, requiredMode = Schema.RequiredMode.REQUIRED)
    private String kind;

    @Schema(description = "Obligatorio en PDF y solo en PDF", nullable = true)
    private Long pdfId;

    @Schema(description = "Obligatorio en QUIZ y solo en QUIZ", nullable = true)
    private Long quizId;

    @Schema(description = "Obligatorio en TOOL y solo en TOOL. Máximo 80 caracteres: a-z, 0-9 y guiones", nullable = true)
    private String toolSlug;

    @Schema(description = "Máximo 140 caracteres", nullable = true)
    private String note;

    @Schema(description = "Por defecto false", nullable = true)
    private Boolean optional;

    @Schema(description = "Solo en QUIZ: de 0 a 10 en pasos de 0,5", nullable = true)
    private Double minScore;
}
