package mathtexpedia.es.api.persistence.userBadge;

import mathtexpedia.es.api.domain.model.pdfComment.CommentStatus;
import mathtexpedia.es.api.persistence.GenericJPADao;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
@Transactional(readOnly = true)
public class BadgeMetricsDao extends GenericJPADao implements BadgeMetricsDataService {

    private static final String USER_ID = "userId";

    @Override
    public long countCompletedQuizzes(long userId) {
        return em.createQuery("SELECT COUNT(a) FROM QuizAttempt a WHERE a.user.id = :userId AND a.unansweredQuestions = 0", Long.class)
                .setParameter(USER_ID, userId).getSingleResult();
    }

    @Override
    public long countPerfectQuizzes(long userId) {
        return em.createQuery("SELECT COUNT(a) FROM QuizAttempt a WHERE a.user.id = :userId AND a.totalQuestions > 0 AND a.correctAnswers = a.totalQuestions", Long.class)
                .setParameter(USER_ID, userId).getSingleResult();
    }

    @Override
    public long countCorrectAnswers(long userId) {
        Long total = em.createQuery("SELECT SUM(a.correctAnswers) FROM QuizAttempt a WHERE a.user.id = :userId", Long.class)
                .setParameter(USER_ID, userId).getSingleResult();
        return total != null ? total : 0;
    }

    @Override
    public long getBestStreak(long userId) {
        // Una incorrecta y una en blanco cortan la racha: las dos se guardan con isCorrect = false
        List<Boolean> answers = em.createQuery(
                "SELECT aa.isCorrect FROM AttemptAnswer aa WHERE aa.attempt.user.id = :userId ORDER BY aa.attempt.submittedAt ASC, aa.attempt.id ASC, aa.id ASC",
                Boolean.class
        ).setParameter(USER_ID, userId).getResultList();

        long best = 0;
        long current = 0;
        for (boolean correct : answers) {
            current = correct ? current + 1 : 0;
            best = Math.max(best, current);
        }
        return best;
    }

    @Override
    public long countCompletedSubjects(long userId) {
        Map<Long, Long> visibleBySubject = toMap(em.createQuery(
                "SELECT q.subject.id, COUNT(q) FROM Quiz q WHERE q.visible = true GROUP BY q.subject.id", Object[].class
        ).getResultList());

        Map<Long, Long> attemptedBySubject = toMap(em.createQuery(
                "SELECT a.quiz.subject.id, COUNT(DISTINCT a.quiz.id) FROM QuizAttempt a WHERE a.user.id = :userId AND a.quiz.visible = true GROUP BY a.quiz.subject.id",
                Object[].class
        ).setParameter(USER_ID, userId).getResultList());

        return visibleBySubject.entrySet().stream()
                .filter(e -> attemptedBySubject.getOrDefault(e.getKey(), 0L) >= e.getValue())
                .count();
    }

    @Override
    public long countDistinctPdfsViewed(long userId) {
        Number count = (Number) em.createNativeQuery("""
                SELECT COUNT(DISTINCT CAST(e.payload ->> 'pdfId' AS bigint))
                FROM user_event e
                WHERE e.user_id = :userId AND e.event_type = 'PDF_VIEWED'
                """)
                .setParameter(USER_ID, userId)
                .getSingleResult();
        return count.longValue();
    }

    @Override
    public long countPublishedComments(long userId) {
        return em.createQuery("SELECT COUNT(c) FROM PdfComment c WHERE c.userAccount.id = :userId AND c.status = :status", Long.class)
                .setParameter(USER_ID, userId)
                .setParameter("status", CommentStatus.PUBLISHED)
                .getSingleResult();
    }

    @Override
    public long countPdfVotes(long userId) {
        return em.createQuery("SELECT COUNT(r) FROM PdfRating r WHERE r.userAccount.id = :userId", Long.class)
                .setParameter(USER_ID, userId).getSingleResult();
    }

    @Override
    public long countLeaguePodiums(long userId) {
        return em.createQuery("SELECT COUNT(r) FROM LeagueResult r WHERE r.userAccount.id = :userId", Long.class)
                .setParameter(USER_ID, userId).getSingleResult();
    }

    @Override
    public long countLeagueWins(long userId) {
        return em.createQuery("SELECT COUNT(r) FROM LeagueResult r WHERE r.userAccount.id = :userId AND r.place = 1", Long.class)
                .setParameter(USER_ID, userId).getSingleResult();
    }

    private static Map<Long, Long> toMap(List<Object[]> rows) {
        Map<Long, Long> map = new HashMap<>();
        for (Object[] row : rows)
            map.put((Long) row[0], (Long) row[1]);
        return map;
    }
}
