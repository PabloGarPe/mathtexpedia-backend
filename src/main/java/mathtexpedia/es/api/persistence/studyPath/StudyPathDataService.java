package mathtexpedia.es.api.persistence.studyPath;

import java.util.Collection;
import java.util.List;

public interface StudyPathDataService {

    /** Pasos de las asignaturas indicadas, en orden de ruta: temas por posición, después el cierre. */
    List<StudyPathStepRow> getBySubjectIds(Collection<Long> subjectIds);

    /** Sustituye los pasos de un tema, o los del cierre si {@code subjectUnitId} es nulo. */
    void replace(long subjectId, Long subjectUnitId, List<StudyPathStep> steps);

    /** Borra los pasos que apuntan al PDF desde una asignatura que ya no es la suya. */
    void deleteByPdfIdOutsideSubject(long pdfId, long subjectId);

    /**
     * Borra los pasos que apuntan a la chuleta desde una asignatura que ya no es la suya o, si ahora es de un tema,
     * desde otro tema o desde el cierre.
     */
    void deleteByCheatSheetIdOutsideScope(long cheatSheetId, long subjectId, Long subjectUnitId);

    /** Borra los pasos que apuntan al cuestionario desde una asignatura que ya no es la suya. */
    void deleteByQuizIdOutsideSubject(long quizId, long subjectId);
}
