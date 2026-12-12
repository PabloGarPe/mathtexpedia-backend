package mathtexpedia.es.api.domain.model.badge;

/** Qué se cuenta para conseguir una insignia. Cada insignia exige un mínimo de una de estas métricas. */
public enum BadgeMetric {

    /** Cuestionarios entregados sin dejar ninguna pregunta en blanco (cuenta cada intento). */
    QUIZZES_COMPLETED,

    /** Intentos con todas las preguntas acertadas. */
    PERFECT_QUIZZES,

    /** Respuestas correctas acumuladas en todos los intentos. */
    CORRECT_ANSWERS,

    /** Mayor racha de respuestas correctas seguidas, en orden cronológico y a través de intentos. Una incorrecta o en blanco la corta. */
    BEST_STREAK,

    /** Asignaturas en las que se ha intentado todos los cuestionarios visibles (al menos uno). */
    SUBJECTS_COMPLETED,

    /** PDFs distintos abiertos. */
    PDFS_VIEWED,

    /** Comentarios publicados (aprobados por moderación). */
    COMMENTS_PUBLISHED,

    /** PDFs votados. */
    PDF_VOTES,

    /** Veces que ha quedado entre los tres primeros de la liga mensual de una asignatura (meses ya cerrados). */
    LEAGUE_PODIUMS,

    /** Veces que ha quedado primero en la liga mensual de una asignatura (meses ya cerrados). */
    LEAGUE_WINS,

    /** Racha de estudio más larga que ha tenido, en días seguidos con cuestionarios entregados o PDFs abiertos. */
    STUDY_STREAK,

    /** 1 si el perfil está completado, 0 si no. */
    PROFILE_COMPLETED
}
