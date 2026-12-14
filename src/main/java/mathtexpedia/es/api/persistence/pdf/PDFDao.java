package mathtexpedia.es.api.persistence.pdf;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import mathtexpedia.es.api.domain.model.pdf.PdfKind;
import mathtexpedia.es.api.persistence.GenericJPADao;
import org.hibernate.Session;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Component
public class PDFDao extends GenericJPADao implements PDFDataService{

    @Override
    @Transactional(readOnly = true)
    public List<PDF> getAll(PdfKind kind) {
        logger.trace("Getting PDFs");
        Session session = em.unwrap(Session.class);
        CriteriaBuilder cb = session.getCriteriaBuilder();

        CriteriaQuery<PDF> cq = cb.createQuery(PDF.class);
        Root<PDF> root = cq.from(PDF.class);
        cq.select(root).where(cb.equal(root.get("kindName"), kind.name()));

        return session.createQuery(cq).getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PDF> getPDF(String pdfName) {
        logger.trace("Getting PDF with name {}", pdfName);
        Session session = em.unwrap(Session.class);
        CriteriaBuilder cb = session.getCriteriaBuilder();

        CriteriaQuery<PDF> cq = cb.createQuery(PDF.class);
        Root<PDF> root = cq.from(PDF.class);

        cq.select(root).where(cb.equal(root.get("name"), pdfName));

        return session.createQuery(cq).getResultList().stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PDF> getAllForSubject(long subjectId, PdfKind kind) {
        logger.trace("Getting PDFs for subject with id {}", subjectId);

        Session session = em.unwrap(Session.class);
        CriteriaBuilder cb = session.getCriteriaBuilder();

        CriteriaQuery<PDF> cq = cb.createQuery(PDF.class);
        Root<PDF> root = cq.from(PDF.class);

        cq.select(root).where(cb.equal(root.get("subject").get("id"), subjectId),
                cb.equal(root.get("kindName"), kind.name()));

        return session.createQuery(cq).getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PDF> getGeneralPDFsForSubject(long subjectId) {
        logger.trace("Getting general PDFs for subject with id {}", subjectId);

        Session session = em.unwrap(Session.class);
        CriteriaBuilder cb = session.getCriteriaBuilder();

        CriteriaQuery<PDF> cq = cb.createQuery(PDF.class);
        Root<PDF> root = cq.from(PDF.class);

        cq.select(root).where(cb.equal(
                root.get("subject").get("id"), subjectId),
                cb.isNull(root.get("subjectUnit"))
        );

        return session.createQuery(cq).getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PDF> getAllForSubjectUnit(long subjectUnitId) {
        logger.trace("Getting PDFs for subject unit with id {}", subjectUnitId);

        Session session = em.unwrap(Session.class);
        CriteriaBuilder cb = session.getCriteriaBuilder();

        CriteriaQuery<PDF> cq = cb.createQuery(PDF.class);
        Root<PDF> root = cq.from(PDF.class);

        cq.select(root).where(cb.equal(root.get("subjectUnit").get("id"), subjectUnitId));

        return session.createQuery(cq).getResultList();
    }


    @Override
    @Transactional
    public PDF createPDF(PDF pdf) {
        logger.trace("Creating PDF {}", pdf);
        em.persist(pdf);
        return pdf;
    }

    @Override
    @Transactional
    public void deletePDF(PDF pdf) {
        logger.trace("Deleting PDF with name {}", pdf.getName());
        em.remove(em.contains(pdf) ? pdf : em.merge(pdf));
    }

    @Override
    @Transactional
    public PDF updatePDF(PDF pdf) {
        logger.trace("Updating PDF {}", pdf);
        return em.merge(pdf);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PDF> getPDFById(long pdfId) {
        logger.trace("Getting PDF with id {}", pdfId);
        Session session = em.unwrap(Session.class);
        CriteriaBuilder cb = session.getCriteriaBuilder();
        CriteriaQuery<PDF> cq = cb.createQuery(PDF.class);
        Root<PDF> root = cq.from(PDF.class);
        cq.select(root).where(cb.equal(root.get("id"), pdfId));
        return session.createQuery(cq).getResultList().stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PDF> getRecent(int limit, PdfKind kind) {
        logger.trace("Getting {} most recent PDFs", limit);
        Session session = em.unwrap(Session.class);
        CriteriaBuilder cb = session.getCriteriaBuilder();
        CriteriaQuery<PDF> cq = cb.createQuery(PDF.class);
        Root<PDF> root = cq.from(PDF.class);
        cq.select(root).where(cb.isNotNull(root.get("lastTimeEdited")), cb.equal(root.get("kindName"), kind.name()))
                .orderBy(cb.desc(root.get("lastTimeEdited")), cb.desc(root.get("id")));
        return session.createQuery(cq).setMaxResults(limit).getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PDF> getRecentBySubjects(Collection<Long> subjectIds, int limit, PdfKind kind) {
        if (subjectIds == null || subjectIds.isEmpty())
            return List.of();

        logger.trace("Getting {} most recent PDFs of subjects {}", limit, subjectIds);
        Session session = em.unwrap(Session.class);
        CriteriaBuilder cb = session.getCriteriaBuilder();
        CriteriaQuery<PDF> cq = cb.createQuery(PDF.class);
        Root<PDF> root = cq.from(PDF.class);
        cq.select(root).where(cb.isNotNull(root.get("lastTimeEdited")), root.get("subject").get("id").in(subjectIds),
                        cb.equal(root.get("kindName"), kind.name()))
                .orderBy(cb.desc(root.get("lastTimeEdited")), cb.desc(root.get("id")));
        return session.createQuery(cq).setMaxResults(limit).getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PDF> getByIds(Collection<Long> pdfIds) {
        if (pdfIds == null || pdfIds.isEmpty())
            return List.of();

        logger.trace("Getting PDFs with ids {}", pdfIds);
        Session session = em.unwrap(Session.class);
        CriteriaBuilder cb = session.getCriteriaBuilder();
        CriteriaQuery<PDF> cq = cb.createQuery(PDF.class);
        Root<PDF> root = cq.from(PDF.class);
        cq.select(root).where(root.get("id").in(pdfIds));
        return session.createQuery(cq).getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PDF> findByNameAndSubjectId(String name, Long subjectId) {
        logger.trace("Getting PDF with name {} and subject with id {}", name, subjectId);
        Session session = em.unwrap(Session.class);
        CriteriaBuilder cb = session.getCriteriaBuilder();
        CriteriaQuery<PDF> cq = cb.createQuery(PDF.class);
        Root<PDF> root = cq.from(PDF.class);
        cq.select(root).where(cb.equal(root.get("name"), name), cb.equal(root.get("subject").get("id"), subjectId));
        return session.createQuery(cq).getResultList().stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PDF> getUnprocessed() {
        Session session = em.unwrap(Session.class);
        CriteriaBuilder cb = session.getCriteriaBuilder();
        CriteriaQuery<PDF> cq = cb.createQuery(PDF.class);
        Root<PDF> root = cq.from(PDF.class);
        cq.select(root).where(cb.isNull(root.get("pageCount")));
        return session.createQuery(cq).getResultList();
    }

    @Override
    @Transactional
    public boolean saveDerivatives(PDF processed) {
        PDF current = em.find(PDF.class, processed.getId());
        if (current == null
                || !Objects.equals(current.getS3Key(), processed.getS3Key())
                || current.getPreviewPages() != processed.getPreviewPages())
            return false;

        current.setPageCount(processed.getPageCount());
        current.setOutline(processed.getOutline());
        current.setPreviewS3Key(processed.getPreviewS3Key());
        return true;
    }

}
