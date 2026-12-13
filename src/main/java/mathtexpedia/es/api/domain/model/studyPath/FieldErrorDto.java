package mathtexpedia.es.api.domain.model.studyPath;

import io.swagger.v3.oas.annotations.media.Schema;

public record FieldErrorDto(
        @Schema(description = "Campo que falla", example = "steps[2].pdfId") String field,
        String message
) {
}
