package mathtexpedia.es.api.persistence.userBadge;

/** Cuánto ha hecho un usuario en cada métrica de {@code BadgeMetric}. Solo lectura. */
public interface BadgeMetricsDataService {

    long countCompletedQuizzes(long userId);

    long countPerfectQuizzes(long userId);

    long countCorrectAnswers(long userId);

    long getBestStreak(long userId);

    long countCompletedSubjects(long userId);

    long countDistinctPdfsViewed(long userId);

    long countPublishedComments(long userId);

    long countPdfVotes(long userId);

    /** Veces entre los tres primeros de la liga mensual de una asignatura. */
    long countLeaguePodiums(long userId);

    /** Veces primero en la liga mensual de una asignatura. */
    long countLeagueWins(long userId);
}
