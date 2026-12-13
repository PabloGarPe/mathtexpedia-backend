package mathtexpedia.es.api.domain.model.studyPath;

import io.swagger.v3.oas.annotations.media.Schema;

public record StudyPathNextStepDto(
        Long stepId,
        @Schema(description = "Nulo si el paso está en el cierre", nullable = true) Long subjectUnitId
) {
}
