package mathtexpedia.es.api.domain.model.studyPath;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record StudyPathDto(
        Long subjectId,
        @Schema(description = "Solo los temas con ruta, por orden de tema") List<StudyPathUnitDto> units,
        @Schema(description = "Cierre de la asignatura: pasos después del último tema") List<StudyPathStepDto> closing
) {
}
