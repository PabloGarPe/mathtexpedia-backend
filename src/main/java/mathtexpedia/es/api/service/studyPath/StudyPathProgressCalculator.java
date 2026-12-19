package mathtexpedia.es.api.service.studyPath;

import mathtexpedia.es.api.domain.model.studyPath.*;
import mathtexpedia.es.api.persistence.studyPath.StudyPathStepRow;

import java.time.Instant;
import java.util.*;

/**
 * Calcula el progreso de un usuario en la ruta de una asignatura. Un PDF o una chuleta están hechos si el usuario los ha
 * abierto alguna vez; un cuestionario, si su mejor nota llega a la mínima, y un simulacro, si alguno entregado de la
 * asignatura (sea cual sea su número de preguntas) llega a la mínima. Las herramientas no tienen seguimiento, y los
 * cuestionarios y chuletas ocultos no existen para el alumno: ninguno de los dos cuenta. Los opcionales informan de su
 * estado pero tampoco cuentan.
 */
public final class StudyPathProgressCalculator {

    static final double DEFAULT_MIN_SCORE = 5;
    private static final double SCORE_TOLERANCE = 1e-9;

    private StudyPathProgressCalculator() {}

    /** Mejor nota (sobre 10) y último intento de un cuestionario, o último simulacro entregado de una asignatura. */
    public record QuizActivity(double bestScore, Instant lastAttemptAt) {}

    public static StudyPathProgressDto calculate(List<StudyPathStepRow> steps, Map<Long, Instant> pdfViews,
                                                 Map<Long, QuizActivity> quizzes) {
        return calculate(steps, pdfViews, quizzes, Map.of(), Map.of());
    }

    /**
     * @param steps           pasos de una sola asignatura, en orden de ruta
     * @param pdfViews        última vez que el usuario abrió cada PDF
     * @param quizzes         actividad del usuario en cada cuestionario
     * @param cheatSheetViews última vez que el usuario abrió cada chuleta
     * @param simulations     actividad del usuario en simulacros, por asignatura (solo los entregados en tiempo)
     */
    public static StudyPathProgressDto calculate(List<StudyPathStepRow> steps, Map<Long, Instant> pdfViews,
                                                 Map<Long, QuizActivity> quizzes, Map<Long, Instant> cheatSheetViews,
                                                 Map<Long, QuizActivity> simulations) {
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

            StudyPathStepProgressDto stepProgress = switch (kind) {
                case PDF -> viewProgress(step, pdfViews.get(step.pdfId()));
                case CHEATSHEET -> viewProgress(step, cheatSheetViews.get(step.cheatSheetId()));
                case QUIZ -> scoreProgress(step, quizzes.get(step.quizId()));
                case SIMULATION -> scoreProgress(step, simulations.get(step.subjectId()));
                case TOOL -> null;
            };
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

    private static StudyPathStepProgressDto viewProgress(StudyPathStepRow step, Instant lastView) {
        return lastView == null ? null : new StudyPathStepProgressDto(step.id(), StudyStepState.DONE, null, lastView);
    }

    private static StudyPathStepProgressDto scoreProgress(StudyPathStepRow step, QuizActivity activity) {
        if (activity == null)
            return null;

        double minScore = step.minScore() == null ? DEFAULT_MIN_SCORE : step.minScore();
        StudyStepState state = activity.bestScore() + SCORE_TOLERANCE >= minScore ? StudyStepState.DONE : StudyStepState.STARTED;

        return new StudyPathStepProgressDto(step.id(), state, activity.bestScore(), activity.lastAttemptAt());
    }
}
