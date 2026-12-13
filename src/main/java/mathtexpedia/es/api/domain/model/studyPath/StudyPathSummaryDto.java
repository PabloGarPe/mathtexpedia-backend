package mathtexpedia.es.api.domain.model.studyPath;

import io.swagger.v3.oas.annotations.media.Schema;

public record StudyPathSummaryDto(
        Long subjectId,
        int done,
        int total,
        @Schema(description = "Primer paso pendiente; nulo si está todo hecho") StudyPathNextStepDto next
) {
}
