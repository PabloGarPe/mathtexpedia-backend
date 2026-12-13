package mathtexpedia.es.api.domain.model.studyPath;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record StudyPathProgressDto(
        @Schema(description = "Pasos hechos, sin contar opcionales ni herramientas") int done,
        @Schema(description = "Pasos que cuentan, incluido el cierre") int total,
        @Schema(description = "Primer paso pendiente; nulo si está todo hecho") StudyPathNextStepDto next,
        List<StudyPathUnitProgressDto> units,
        @Schema(description = "Solo los pasos con actividad; el resto están pendientes") List<StudyPathStepProgressDto> steps
) {
}
