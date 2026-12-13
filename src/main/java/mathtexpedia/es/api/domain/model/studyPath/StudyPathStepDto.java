package mathtexpedia.es.api.domain.model.studyPath;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record StudyPathStepDto(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Long id,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) StudyStepKind kind,
        @Schema(description = "Solo en PDF") Long pdfId,
        @Schema(description = "Solo en QUIZ") Long quizId,
        @Schema(description = "Solo en TOOL") String toolSlug,
        @Schema(description = "Frase del administrador para el alumno") String note,
        @Schema(description = "Se ve, pero no cuenta para el progreso", requiredMode = Schema.RequiredMode.REQUIRED) boolean optional,
        @Schema(description = "Solo en QUIZ. Nota mínima para dar el paso por hecho; si falta, 5") Double minScore
) {
}
