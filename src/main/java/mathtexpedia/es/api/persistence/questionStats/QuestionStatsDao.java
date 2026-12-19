package mathtexpedia.es.api.persistence.questionStats;

import mathtexpedia.es.api.persistence.GenericJPADao;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

@Repository
public class QuestionStatsDao extends GenericJPADao implements QuestionStatsDataService {

    @Override
    @Transactional
    public void recordPick(long questionId, long optionId) {
        logger.trace("Recording pick of option {} in question {}", optionId, questionId);

        em.createNativeQuery("""
                        INSERT INTO question_option_stats (question_id, option_id, picks)
                        VALUES (:questionId, :optionId, 1)
                        ON CONFLICT (question_id, option_id)
                        DO UPDATE SET picks = question_option_stats.picks + 1
                        """)
                .setParameter("questionId", questionId)
                .setParameter("optionId", optionId)
                .executeUpdate();
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuestionAnswerTotals> getTotals(Collection<Long> questionIds) {
        logger.trace("Finding answer totals of questions {}", questionIds);

        if (questionIds.isEmpty())
            return List.of();

        return em.createQuery("""
                        SELECT new mathtexpedia.es.api.persistence.questionStats.QuestionAnswerTotals(
                            s.questionId, SUM(s.picks), SUM(CASE WHEN o.isCorrect = true THEN s.picks ELSE 0L END))
                        FROM QuestionOptionStats s JOIN Option o ON o.id = s.optionId
                        WHERE s.questionId IN :questionIds
                        GROUP BY s.questionId
                        """, QuestionAnswerTotals.class)
                .setParameter("questionIds", questionIds)
                .getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuestionOptionStats> getByQuizId(long quizId) {
        logger.trace("Finding option stats of quiz {}", quizId);

        return em.createQuery("""
                        SELECT s FROM QuestionOptionStats s
                        WHERE s.questionId IN (SELECT q.id FROM Question q WHERE q.quiz.id = :quizId)
                        """, QuestionOptionStats.class)
                .setParameter("quizId", quizId)
                .getResultList();
    }

    @Override
    @Transactional
    public void deleteByQuestionId(long questionId) {
        logger.trace("Deleting stats of question {}", questionId);

        em.createQuery("DELETE FROM QuestionOptionStats s WHERE s.questionId = :questionId")
                .setParameter("questionId", questionId)
                .executeUpdate();
    }

    @Override
    @Transactional
    public void deleteByOptionId(long optionId) {
        logger.trace("Deleting stats of option {}", optionId);

        em.createQuery("DELETE FROM QuestionOptionStats s WHERE s.optionId = :optionId")
                .setParameter("optionId", optionId)
                .executeUpdate();
    }

    @Override
    @Transactional
    public void deleteByQuizId(long quizId) {
        logger.trace("Deleting stats of the questions of quiz {}", quizId);

        em.createQuery("DELETE FROM QuestionOptionStats s WHERE s.questionId IN " +
                        "(SELECT q.id FROM Question q WHERE q.quiz.id = :quizId)")
                .setParameter("quizId", quizId)
                .executeUpdate();
    }
}
