package mathtexpedia.es.api.service.studyPath;

import mathtexpedia.es.api.domain.model.studyPath.StudyPathNextStepDto;
import mathtexpedia.es.api.domain.model.studyPath.StudyPathProgressDto;
import mathtexpedia.es.api.domain.model.studyPath.StudyPathUnitProgressDto;
import mathtexpedia.es.api.domain.model.studyPath.StudyStepState;
import mathtexpedia.es.api.persistence.studyPath.StudyPathStepRow;
import mathtexpedia.es.api.service.studyPath.StudyPathProgressCalculator.QuizActivity;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class StudyPathProgressCalculatorTest {

    private static final Instant NOW = Instant.parse("2026-12-10T18:02:00Z");

    private static StudyPathStepRow pdf(long id, Long unit, long pdfId, boolean optional) {
        return new StudyPathStepRow(id, 1L, unit, "PDF", pdfId, null, null, null, null, null, null, null, null, optional, null);
    }

    private static StudyPathStepRow quiz(long id, Long unit, long quizId, boolean visible, Double minScore) {
        return new StudyPathStepRow(id, 1L, unit, "QUIZ", null, quizId, visible, null, null, null, null, null, null, false, minScore);
    }

    private static StudyPathStepRow tool(long id, Long unit) {
        return new StudyPathStepRow(id, 1L, unit, "TOOL", null, null, null, null, null, null, null, "calculadora", null, false, null);
    }

    @Test
    void optionalToolAndHiddenStepsDoNotCount() {
        StudyPathProgressDto progress = StudyPathProgressCalculator.calculate(
                List.of(pdf(1, 10L, 100, true), tool(2, 10L), quiz(3, 10L, 200, false, null), pdf(4, 10L, 101, false)),
                Map.of(100L, NOW), Map.of());

        assertEquals(0, progress.done());
        assertEquals(1, progress.total());
        assertEquals(new StudyPathNextStepDto(4L, 10L), progress.next());
        assertEquals(List.of(1L), progress.steps().stream().map(step -> step.stepId()).toList());
    }

    @Test
    void quizIsDoneOnlyWhenBestScoreReachesTheMinimum() {
        StudyPathProgressDto progress = StudyPathProgressCalculator.calculate(
                List.of(quiz(1, 10L, 200, true, null), quiz(2, 10L, 201, true, 7.5)),
                Map.of(), Map.of(200L, new QuizActivity(5, NOW), 201L, new QuizActivity(7, NOW)));

        assertEquals(StudyStepState.DONE, progress.steps().get(0).state());
        assertEquals(StudyStepState.STARTED, progress.steps().get(1).state());
        assertEquals(7.0, progress.steps().get(1).bestScore());
        assertEquals(List.of(new StudyPathUnitProgressDto(10L, 1, 2)), progress.units());
    }

    @Test
    void closingCountsForTheSubjectAndNextIsNullWhenEverythingIsDone() {
        List<StudyPathStepRow> steps = List.of(pdf(1, 10L, 100, false), pdf(2, null, 101, false));

        StudyPathProgressDto halfway = StudyPathProgressCalculator.calculate(steps, Map.of(100L, NOW), Map.of());
        assertEquals(new StudyPathNextStepDto(2L, null), halfway.next());
        assertEquals(List.of(new StudyPathUnitProgressDto(10L, 1, 1)), halfway.units());

        StudyPathProgressDto finished = StudyPathProgressCalculator.calculate(
                steps, Map.of(100L, NOW, 101L, NOW), Map.of());
        assertEquals(2, finished.done());
        assertEquals(2, finished.total());
        assertNull(finished.next());
    }
}
