package mathtexpedia.es.api.persistence.simulation;

import mathtexpedia.es.api.persistence.GenericJPADao;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public class SimulationDao extends GenericJPADao implements SimulationDataService {

    @Override
    @Transactional(readOnly = true)
    public List<SimulationCandidate> getCandidates(long subjectId, List<Long> subjectUnitIds) {
        logger.trace("Getting simulation candidates for subject {} and units {}", subjectId, subjectUnitIds);

        boolean filterUnits = subjectUnitIds != null && !subjectUnitIds.isEmpty();

        var query = em.createQuery(
                "SELECT new mathtexpedia.es.api.persistence.simulation.SimulationCandidate(q.id, u.id) "
                        + "FROM Question q JOIN q.quiz z LEFT JOIN z.subjectUnit u "
                        + "WHERE z.subject.id = :subjectId AND z.visible = true "
                        + (filterUnits ? "AND u.id IN :unitIds " : "")
                        + "AND EXISTS (SELECT 1 FROM Option o WHERE o.question = q AND o.isCorrect = true)",
                SimulationCandidate.class)
                .setParameter("subjectId", subjectId);
        if (filterUnits)
            query.setParameter("unitIds", subjectUnitIds);

        return query.getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Simulation> getByIdAndUserId(long id, long userId) {
        return em.createQuery("SELECT s FROM Simulation s WHERE s.id = :id AND s.user.id = :userId", Simulation.class)
                .setParameter("id", id)
                .setParameter("userId", userId)
                .getResultList().stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Simulation> getSubmittedByUserId(long userId, Long subjectId, int limit) {
        var query = em.createQuery("SELECT s FROM Simulation s WHERE s.user.id = :userId AND s.submittedAt IS NOT NULL "
                        + (subjectId != null ? "AND s.subject.id = :subjectId " : "")
                        + "ORDER BY s.submittedAt DESC, s.id DESC", Simulation.class)
                .setParameter("userId", userId)
                .setMaxResults(limit);
        if (subjectId != null)
            query.setParameter("subjectId", subjectId);

        return query.getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SimulationBestScore> getBestScores(long userId, Collection<Long> subjectIds) {
        if (subjectIds == null || subjectIds.isEmpty())
            return List.of();

        return em.createQuery("""
                        SELECT new mathtexpedia.es.api.persistence.simulation.SimulationBestScore(
                            s.subject.id, MAX(s.score), MAX(s.submittedAt))
                        FROM Simulation s
                        WHERE s.user.id = :userId AND s.subject.id IN :subjectIds
                          AND s.submittedAt IS NOT NULL AND s.outOfTime = false
                        GROUP BY s.subject.id
                        """, SimulationBestScore.class)
                .setParameter("userId", userId)
                .setParameter("subjectIds", subjectIds)
                .getResultList();
    }

    @Override
    @Transactional
    public Simulation create(Simulation simulation) {
        em.persist(simulation);
        return simulation;
    }

    @Override
    @Transactional
    public Simulation update(Simulation simulation) {
        return em.merge(simulation);
    }

    @Override
    @Transactional
    public void deleteBySubjectId(long subjectId) {
        em.createQuery("DELETE FROM Simulation s WHERE s.subject.id = :subjectId")
                .setParameter("subjectId", subjectId)
                .executeUpdate();
    }
}
