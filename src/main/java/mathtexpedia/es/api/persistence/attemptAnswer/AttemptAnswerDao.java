package mathtexpedia.es.api.persistence.attemptAnswer;

import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import mathtexpedia.es.api.persistence.GenericJPADao;
import org.hibernate.Session;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public class AttemptAnswerDao extends GenericJPADao implements AttemptAnswerDataService {

    @Override
    @Transactional(readOnly = true)
    public List<AttemptAnswer> getAttemptAnswersByAttempt(long attemptId) {
        logger.trace("Finding attempt answers by attempt id {}", attemptId);

        Session session = em.unwrap(Session.class);
        CriteriaBuilder cb = session.getCriteriaBuilder();

        CriteriaQuery<AttemptAnswer> cq = cb.createQuery(AttemptAnswer.class);
        Root<AttemptAnswer> root = cq.from(AttemptAnswer.class);

        cq.select(root).where(cb.equal(root.get("attempt").get("id"), attemptId));

        return session.createQuery(cq).getResultList();
    }

    @Override
    @Transactional
    public AttemptAnswer saveAttempt(AttemptAnswer attempt) {
        logger.trace("Saving attempt answer {}", attempt);

        em.persist(attempt);
        return attempt;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> getFailedQuestionIds(long userId, Long subjectId) {
        logger.trace("Finding failed question ids for user {} and subject {}", userId, subjectId);

        TypedQuery<Long> query = em.createQuery(
                "SELECT aa.question.id FROM AttemptAnswer aa " +
                        "WHERE aa.attempt.user.id = :userId AND aa.isCorrect = false AND aa.selectedOption IS NOT NULL " +
                        "AND aa.question.quiz.visible = true " +
                        (subjectId != null ? "AND aa.question.quiz.subject.id = :subjectId " : "") +
                        "GROUP BY aa.question.id " +
                        "ORDER BY COUNT(aa) DESC, MAX(aa.attempt.submittedAt) DESC, aa.question.id ASC",
                Long.class
        );
        query.setParameter("userId", userId);
        if (subjectId != null)
            query.setParameter("subjectId", subjectId);
        return query.getResultList();
    }

    @Override
    @Transactional
    public void deleteByQuizId(long quizId) {
        logger.trace("Deleting attempt answers of quiz with id {}", quizId);

        em.createQuery("DELETE FROM AttemptAnswer aa WHERE aa.attempt.id IN " +
                        "(SELECT a.id FROM QuizAttempt a WHERE a.quiz.id = :quizId)")
                .setParameter("quizId", quizId)
                .executeUpdate();
    }
}
