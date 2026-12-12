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
}
