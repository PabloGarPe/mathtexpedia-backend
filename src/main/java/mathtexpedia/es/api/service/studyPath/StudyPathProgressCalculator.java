package mathtexpedia.es.api.service.studyPath;

import mathtexpedia.es.api.domain.model.studyPath.*;
import mathtexpedia.es.api.persistence.studyPath.StudyPathStepRow;

import java.time.Instant;
import java.util.*;

/**
 * Calcula el progreso de un usuario en la ruta de una asignatura. Un PDF está hecho si lo ha abierto alguna vez y un
 * cuestionario si su mejor nota llega a la mínima. Las herramientas no tienen seguimiento y los cuestionarios ocultos
 * no existen para el alumno: ninguno de los dos cuenta. Los opcionales informan de su estado pero tampoco cuentan.
 */
public final class StudyPathProgressCalculator {

    static final double DEFAULT_MIN_SCORE = 5;
    private static final double SCORE_TOLERANCE = 1e-9;

    private StudyPathProgressCalculator() {}

    /** Mejor nota (sobre 10) y último intento de un cuestionario. */
    public record QuizActivity(double bestScore, Instant lastAttemptAt) {}

    /**
     * @param steps    pasos de una sola asignatura, en orden de ruta
     * @param pdfViews última vez que el usuario abrió cada PDF
     * @param quizzes  actividad del usuario en cada cuestionario
     */
    public static StudyPathProgressDto calculate(List<StudyPathStepRow> steps, Map<Long, Instant> pdfViews,
                                                 Map<Long, QuizActivity> quizzes) {
        int done = 0;
        int total = 0;
        StudyPathNextStepDto next = null;
        Map<Long, int[]> units = new LinkedHashMap<>();
        List<StudyPathStepProgressDto> progress = new ArrayList<>();

        for (StudyPathStepRow step : steps) {
            if (step.isHidden())
                continue;

            int[] unit = step.subjectUnitId() == null
                    ? null
                    : units.computeIfAbsent(step.subjectUnitId(), id -> new int[2]);

            StudyStepKind kind = StudyStepKind.valueOf(step.kind());
            if (kind == StudyStepKind.TOOL)
                continue;

            StudyPathStepProgressDto stepProgress = kind == StudyStepKind.PDF
                    ? pdfProgress(step, pdfViews.get(step.pdfId()))
                    : quizProgress(step, quizzes.get(step.quizId()));
            if (stepProgress != null)
                progress.add(stepProgress);

            if (step.optional())
                continue;

            boolean isDone = stepProgress != null && stepProgress.state() == StudyStepState.DONE;
            total++;
            if (unit != null)
                unit[1]++;

            if (isDone) {
                done++;
                if (unit != null)
                    unit[0]++;
            } else if (next == null) {
                next = new StudyPathNextStepDto(step.id(), step.subjectUnitId());
            }
        }

        List<StudyPathUnitProgressDto> unitProgress = units.entrySet().stream()
                .map(unit -> new StudyPathUnitProgressDto(unit.getKey(), unit.getValue()[0], unit.getValue()[1]))
                .toList();

        return new StudyPathProgressDto(done, total, next, unitProgress, progress);
    }

    private static StudyPathStepProgressDto pdfProgress(StudyPathStepRow step, Instant lastView) {
        return lastView == null ? null : new StudyPathStepProgressDto(step.id(), StudyStepState.DONE, null, lastView);
    }

    private static StudyPathStepProgressDto quizProgress(StudyPathStepRow step, QuizActivity activity) {
        if (activity == null)
            return null;

        double minScore = step.minScore() == null ? DEFAULT_MIN_SCORE : step.minScore();
        StudyStepState state = activity.bestScore() + SCORE_TOLERANCE >= minScore ? StudyStepState.DONE : StudyStepState.STARTED;

        return new StudyPathStepProgressDto(step.id(), state, activity.bestScore(), activity.lastAttemptAt());
    }
}
