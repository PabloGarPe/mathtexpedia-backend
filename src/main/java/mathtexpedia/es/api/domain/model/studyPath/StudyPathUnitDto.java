package mathtexpedia.es.api.domain.model.studyPath;

import java.util.List;

public record StudyPathUnitDto(Long subjectUnitId, List<StudyPathStepDto> steps) {
}
