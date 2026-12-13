package mathtexpedia.es.api.persistence.subjectUnitTool;

import mathtexpedia.es.api.domain.model.tool.ToolUnitDto;
import mathtexpedia.es.api.persistence.GenericJPADao;
import mathtexpedia.es.api.persistence.subjectUnit.SubjectUnit;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class SubjectUnitToolDao extends GenericJPADao implements SubjectUnitToolDataService {

    @Override
    @Transactional(readOnly = true)
    public Map<Long, List<String>> getSlugsByUnitIds(Collection<Long> unitIds) {
        logger.trace("Getting tools of {} subject units", unitIds.size());

        Map<Long, List<String>> slugsByUnit = new LinkedHashMap<>();
        if (unitIds.isEmpty())
            return slugsByUnit;

        List<Object[]> rows = em.createQuery(
                        "SELECT t.subjectUnit.id, t.toolSlug FROM SubjectUnitTool t WHERE t.subjectUnit.id IN :unitIds " +
                                "ORDER BY t.subjectUnit.id, t.position, t.id", Object[].class)
                .setParameter("unitIds", unitIds)
                .getResultList();
        for (Object[] row : rows)
            slugsByUnit.computeIfAbsent((Long) row[0], key -> new ArrayList<>()).add((String) row[1]);
        return slugsByUnit;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ToolUnitDto> getUnitsBySlug(String toolSlug) {
        logger.trace("Getting subject units of tool {}", toolSlug);

        return em.createQuery(
                        "SELECT u.id, u.subject.id, u.name, u.position FROM SubjectUnitTool t JOIN t.subjectUnit u " +
                                "WHERE t.toolSlug = :toolSlug ORDER BY u.subject.id, u.position, u.id", Object[].class)
                .setParameter("toolSlug", toolSlug)
                .getResultList()
                .stream()
                .map(row -> new ToolUnitDto((Long) row[0], (Long) row[1], (String) row[2], (Integer) row[3]))
                .toList();
    }

    @Override
    @Transactional
    public void replaceForUnit(long unitId, List<String> toolSlugs) {
        logger.trace("Replacing tools of subject unit {} with {} new ones", unitId, toolSlugs.size());

        em.createQuery("DELETE FROM SubjectUnitTool t WHERE t.subjectUnit.id = :unitId")
                .setParameter("unitId", unitId)
                .executeUpdate();
        // Los borrados deben llegar a la base de datos antes que los inserts, o chocaría la unicidad (tema, herramienta)
        em.flush();

        for (int i = 0; i < toolSlugs.size(); i++) {
            SubjectUnitTool tool = new SubjectUnitTool();
            tool.setSubjectUnit(em.getReference(SubjectUnit.class, unitId));
            tool.setToolSlug(toolSlugs.get(i));
            tool.setPosition(i);
            em.persist(tool);
        }
    }
}
