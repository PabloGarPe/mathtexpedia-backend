package mathtexpedia.es.api.persistence.studyPath;

/**
 * Paso de una ruta leído en una sola consulta, sin cargar las entidades a las que apunta.
 *
 * @param subjectUnitId     nulo en los pasos del cierre
 * @param quizVisible       nulo si el paso no es un cuestionario
 * @param cheatSheetVisible nulo si el paso no es una chuleta
 */
public record StudyPathStepRow(Long id, Long subjectId, Long subjectUnitId, String kind, Long pdfId, Long quizId,
                               Boolean quizVisible, Long cheatSheetId, Boolean cheatSheetVisible, Integer questionCount,
                               Integer timeLimitMinutes, String toolSlug, String note, boolean optional, Double minScore) {

    /** Los pasos de cuestionarios y chuletas ocultos solo los ve el administrador. */
    public boolean isHidden() {
        return Boolean.FALSE.equals(quizVisible) || Boolean.FALSE.equals(cheatSheetVisible);
    }
}
