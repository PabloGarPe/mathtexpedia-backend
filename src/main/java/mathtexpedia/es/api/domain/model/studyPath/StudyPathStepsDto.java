package mathtexpedia.es.api.domain.model.studyPath;

import java.util.List;

/** Pasos guardados de un tema o del cierre. */
public record StudyPathStepsDto(List<StudyPathStepDto> steps) {
}
