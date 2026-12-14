package mathtexpedia.es.api.persistence.cheatSheet;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import mathtexpedia.es.api.persistence.GenericJPADao;
import org.hibernate.Session;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class CheatSheetDao extends GenericJPADao implements CheatSheetDataService {

    @Override
    @Transactional(readOnly = true)
    public Optional<CheatSheet> getById(long id) {
        logger.trace("Getting cheat sheet with id {}", id);

        return Optional.ofNullable(em.find(CheatSheet.class, id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CheatSheet> getAll(Long subjectId, Long subjectUnitId, boolean visibleOnly) {
        logger.trace("Getting cheat sheets (subject {}, unit {}, visibleOnly {})", subjectId, subjectUnitId, visibleOnly);

        Session session = em.unwrap(Session.class);
        CriteriaBuilder cb = session.getCriteriaBuilder();

        CriteriaQuery<CheatSheet> cq = cb.createQuery(CheatSheet.class);
        Root<CheatSheet> root = cq.from(CheatSheet.class);

        List<Predicate> filters = new ArrayList<>();
        if (subjectId != null)
            filters.add(cb.equal(root.get("subject").get("id"), subjectId));
        if (subjectUnitId != null)
            filters.add(cb.equal(root.get("subjectUnit").get("id"), subjectUnitId));
        if (visibleOnly)
            filters.add(cb.isTrue(root.get("visible")));

        cq.select(root).where(filters.toArray(new Predicate[0]))
                .orderBy(cb.asc(cb.lower(root.get("title"))), cb.asc(root.get("id")));

        return session.createQuery(cq).getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsBySubjectId(long subjectId) {
        return !em.createQuery("SELECT c.id FROM CheatSheet c WHERE c.subject.id = :subjectId", Long.class)
                .setParameter("subjectId", subjectId)
                .setMaxResults(1)
                .getResultList()
                .isEmpty();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsBySubjectUnitId(long subjectUnitId) {
        return !em.createQuery("SELECT c.id FROM CheatSheet c WHERE c.subjectUnit.id = :unitId", Long.class)
                .setParameter("unitId", subjectUnitId)
                .setMaxResults(1)
                .getResultList()
                .isEmpty();
    }

    @Override
    @Transactional
    public CheatSheet create(CheatSheet cheatSheet) {
        logger.trace("Creating cheat sheet {}", cheatSheet.getTitle());

        em.persist(cheatSheet);
        return cheatSheet;
    }

    @Override
    @Transactional
    public CheatSheet update(CheatSheet cheatSheet) {
        logger.trace("Updating cheat sheet with id {}", cheatSheet.getId());

        return em.merge(cheatSheet);
    }

    @Override
    @Transactional
    public void delete(CheatSheet cheatSheet) {
        logger.trace("Deleting cheat sheet with id {}", cheatSheet.getId());

        em.remove(em.contains(cheatSheet) ? cheatSheet : em.merge(cheatSheet));
    }
}
