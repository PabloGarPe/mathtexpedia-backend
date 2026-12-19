package mathtexpedia.es.api.domain.model.studyPath;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

/** {@code bestScore} (sobre 10) solo viene en los cuestionarios y los simulacros. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record StudyPathStepProgressDto(Long stepId, StudyStepState state, Double bestScore, Instant lastActivityAt) {
}
