package mathtexpedia.es.api.persistence.studyPath;

import mathtexpedia.es.api.persistence.GenericJPADao;
import mathtexpedia.es.api.persistence.subject.Subject;
import mathtexpedia.es.api.persistence.subjectUnit.SubjectUnit;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

@Repository
public class StudyPathDao extends GenericJPADao implements StudyPathDataService {

    private static final String SUBJECT_ID_PARAM = "subjectId";

    @Override
    @Transactional(readOnly = true)
    public List<StudyPathStepRow> getBySubjectIds(Collection<Long> subjectIds) {
        if (subjectIds == null || subjectIds.isEmpty())
            return List.of();

        logger.trace("Getting study path steps of {} subjects", subjectIds.size());

        return em.createQuery("""
                        SELECT new mathtexpedia.es.api.persistence.studyPath.StudyPathStepRow(
                            s.id, s.subject.id, u.id, s.kind, p.id, q.id, q.visible, c.id, c.visible, s.questionCount,
                            s.timeLimitMinutes, s.toolSlug, s.note, s.optional, s.minScore)
                        FROM StudyPathStep s
                        LEFT JOIN s.subjectUnit u
                        LEFT JOIN s.pdf p
                        LEFT JOIN s.quiz q
                        LEFT JOIN s.cheatSheet c
                        WHERE s.subject.id IN :subjectIds
                        ORDER BY u.position ASC NULLS LAST, u.id ASC NULLS LAST, s.position ASC
                        """, StudyPathStepRow.class)
                .setParameter("subjectIds", subjectIds)
                .getResultList();
    }

    @Override
    @Transactional
    public void replace(long subjectId, Long subjectUnitId, List<StudyPathStep> steps) {
        logger.trace("Replacing study path of subject {} (unit: {}) with {} steps", subjectId, subjectUnitId, steps.size());

        if (subjectUnitId == null)
            em.createQuery("DELETE FROM StudyPathStep s WHERE s.subject.id = :subjectId AND s.subjectUnit IS NULL")
                    .setParameter(SUBJECT_ID_PARAM, subjectId)
                    .executeUpdate();
        else
            em.createQuery("DELETE FROM StudyPathStep s WHERE s.subjectUnit.id = :unitId")
                    .setParameter("unitId", subjectUnitId)
                    .executeUpdate();

        for (StudyPathStep step : steps) {
            step.setSubject(em.getReference(Subject.class, subjectId));
            step.setSubjectUnit(subjectUnitId == null ? null : em.getReference(SubjectUnit.class, subjectUnitId));
            em.persist(step);
        }
    }

    @Override
    @Transactional
    public void deleteByPdfIdOutsideSubject(long pdfId, long subjectId) {
        em.createQuery("DELETE FROM StudyPathStep s WHERE s.pdf.id = :pdfId AND s.subject.id <> :subjectId")
                .setParameter("pdfId", pdfId)
                .setParameter(SUBJECT_ID_PARAM, subjectId)
                .executeUpdate();
    }

    @Override
    @Transactional
    public void deleteByCheatSheetIdOutsideScope(long cheatSheetId, long subjectId, Long subjectUnitId) {
        // Una chuleta de un tema solo puede estar en pasos de ese tema; una sin tema, en cualquier paso de su asignatura
        var query = em.createQuery("DELETE FROM StudyPathStep s WHERE s.cheatSheet.id = :cheatSheetId AND (s.subject.id <> :subjectId"
                        + (subjectUnitId == null ? "" : " OR s.subjectUnit IS NULL OR s.subjectUnit.id <> :unitId") + ")")
                .setParameter("cheatSheetId", cheatSheetId)
                .setParameter(SUBJECT_ID_PARAM, subjectId);
        if (subjectUnitId != null)
            query.setParameter("unitId", subjectUnitId);
        query.executeUpdate();
    }

    @Override
    @Transactional
    public void deleteByQuizIdOutsideSubject(long quizId, long subjectId) {
        em.createQuery("DELETE FROM StudyPathStep s WHERE s.quiz.id = :quizId AND s.subject.id <> :subjectId")
                .setParameter("quizId", quizId)
                .setParameter(SUBJECT_ID_PARAM, subjectId)
                .executeUpdate();
    }
}
