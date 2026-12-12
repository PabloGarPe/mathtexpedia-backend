package mathtexpedia.es.api.persistence.league;

import mathtexpedia.es.api.domain.model.userAccount.UserStatus;
import mathtexpedia.es.api.persistence.GenericJPADao;
import mathtexpedia.es.api.persistence.subject.Subject;
import mathtexpedia.es.api.persistence.user.UserAccount;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Repository
public class LeagueDao extends GenericJPADao implements LeagueDataService {

    @Override
    @Transactional(readOnly = true)
    public List<LeagueBestScoreRow> getBestScores(long subjectId, Instant from, Instant to) {
        logger.trace("Getting best quiz scores of subject {} between {} and {}", subjectId, from, to);

        return em.createQuery(
                "SELECT new mathtexpedia.es.api.persistence.league.LeagueBestScoreRow(" +
                        "a.user.id, a.user.username, a.user.avatarUpdatedAt, a.quiz.id, MAX(a.adjustedScore)) " +
                        "FROM QuizAttempt a " +
                        "WHERE a.quiz.subject.id = :subjectId AND a.quiz.visible = true " +
                        "AND a.user.leaderboardVisible = true AND a.user.username IS NOT NULL AND a.user.status = :active " +
                        "AND a.submittedAt >= :from AND a.submittedAt < :to " +
                        "GROUP BY a.user.id, a.user.username, a.user.avatarUpdatedAt, a.quiz.id",
                LeagueBestScoreRow.class
        )
                .setParameter("subjectId", subjectId)
                .setParameter("active", UserStatus.ACTIVE)
                .setParameter("from", from)
                .setParameter("to", to)
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> getSubjectIdsWithAttempts(Instant from, Instant to) {
        logger.trace("Getting subjects with attempts between {} and {}", from, to);

        return em.createQuery(
                "SELECT DISTINCT a.quiz.subject.id FROM QuizAttempt a " +
                        "WHERE a.quiz.visible = true AND a.submittedAt >= :from AND a.submittedAt < :to",
                Long.class
        ).setParameter("from", from).setParameter("to", to).getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasResults(long subjectId, LocalDate month) {
        logger.trace("Checking league results of subject {} for {}", subjectId, month);

        return em.createQuery("SELECT COUNT(r) FROM LeagueResult r WHERE r.subject.id = :subjectId AND r.month = :month", Long.class)
                .setParameter("subjectId", subjectId)
                .setParameter("month", month)
                .getSingleResult() > 0;
    }

    @Override
    @Transactional
    public void saveResult(long subjectId, LocalDate month, long userId, int place, double score) {
        logger.trace("Saving league result: subject {}, month {}, user {}, place {}", subjectId, month, userId, place);

        LeagueResult result = new LeagueResult();
        result.setSubject(em.getReference(Subject.class, subjectId));
        result.setUserAccount(em.getReference(UserAccount.class, userId));
        result.setMonth(month);
        result.setPlace(place);
        result.setScore(score);
        em.persist(result);
    }
}
