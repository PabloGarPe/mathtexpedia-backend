package mathtexpedia.es.api.domain.model.badge;

import static mathtexpedia.es.api.domain.model.badge.BadgeMetric.*;

/**
 * Catálogo de insignias. Cada una se consigue al llegar a {@code threshold} en su métrica y da {@code points} para el nivel.
 * Los nombres son estables: se guardan en base de datos, así que no se renombran ni se reordenan sus constantes en uso.
 */
public enum Badge {

    QUIZZES_COMPLETED_1(QUIZZES_COMPLETED, 1, 10),
    QUIZZES_COMPLETED_10(QUIZZES_COMPLETED, 10, 25),
    QUIZZES_COMPLETED_50(QUIZZES_COMPLETED, 50, 50),
    QUIZZES_COMPLETED_200(QUIZZES_COMPLETED, 200, 100),

    PERFECT_QUIZZES_1(PERFECT_QUIZZES, 1, 10),
    PERFECT_QUIZZES_5(PERFECT_QUIZZES, 5, 25),
    PERFECT_QUIZZES_25(PERFECT_QUIZZES, 25, 50),

    CORRECT_ANSWERS_100(CORRECT_ANSWERS, 100, 10),
    CORRECT_ANSWERS_500(CORRECT_ANSWERS, 500, 25),
    CORRECT_ANSWERS_2000(CORRECT_ANSWERS, 2000, 50),
    CORRECT_ANSWERS_10000(CORRECT_ANSWERS, 10000, 100),

    BEST_STREAK_10(BEST_STREAK, 10, 10),
    BEST_STREAK_50(BEST_STREAK, 50, 25),
    BEST_STREAK_100(BEST_STREAK, 100, 50),

    SUBJECTS_COMPLETED_1(SUBJECTS_COMPLETED, 1, 25),
    SUBJECTS_COMPLETED_3(SUBJECTS_COMPLETED, 3, 50),
    SUBJECTS_COMPLETED_10(SUBJECTS_COMPLETED, 10, 100),

    PDFS_VIEWED_1(PDFS_VIEWED, 1, 5),
    PDFS_VIEWED_10(PDFS_VIEWED, 10, 15),
    PDFS_VIEWED_50(PDFS_VIEWED, 50, 30),

    COMMENTS_PUBLISHED_1(COMMENTS_PUBLISHED, 1, 10),
    COMMENTS_PUBLISHED_10(COMMENTS_PUBLISHED, 10, 25),
    COMMENTS_PUBLISHED_50(COMMENTS_PUBLISHED, 50, 50),

    PDF_VOTES_1(PDF_VOTES, 1, 5),
    PDF_VOTES_10(PDF_VOTES, 10, 15),
    PDF_VOTES_50(PDF_VOTES, 50, 30),

    LEAGUE_PODIUMS_1(LEAGUE_PODIUMS, 1, 25),
    LEAGUE_PODIUMS_5(LEAGUE_PODIUMS, 5, 50),

    LEAGUE_WINS_1(LEAGUE_WINS, 1, 50),
    LEAGUE_WINS_3(LEAGUE_WINS, 3, 100),

    STUDY_STREAK_3(STUDY_STREAK, 3, 10),
    STUDY_STREAK_7(STUDY_STREAK, 7, 25),
    STUDY_STREAK_30(STUDY_STREAK, 30, 75),
    STUDY_STREAK_100(STUDY_STREAK, 100, 150),

    PROFILE_COMPLETED_1(PROFILE_COMPLETED, 1, 10);

    private final BadgeMetric metric;
    private final long threshold;
    private final int points;

    Badge(BadgeMetric metric, long threshold, int points) {
        this.metric = metric;
        this.threshold = threshold;
        this.points = points;
    }

    public BadgeMetric getMetric() {
        return metric;
    }

    public long getThreshold() {
        return threshold;
    }

    public int getPoints() {
        return points;
    }
}
