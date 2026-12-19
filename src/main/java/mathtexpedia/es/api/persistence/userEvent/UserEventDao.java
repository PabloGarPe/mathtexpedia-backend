package mathtexpedia.es.api.persistence.userEvent;

import mathtexpedia.es.api.domain.model.pdf.PdfKind;
import mathtexpedia.es.api.domain.model.userEvent.EventType;
import mathtexpedia.es.api.persistence.GenericJPADao;
import mathtexpedia.es.api.persistence.user.UserAccount;
import org.hibernate.query.NativeQuery;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class UserEventDao extends GenericJPADao implements UserEventDataService {

    @Override
    @Transactional
    public void record(UserAccount user, EventType type, String payload) {
        logger.trace("Recording user event for user {} with type {} and payload {}", user, type, payload);

        UserEvent userEvent = new UserEvent();
        userEvent.setUserAccount(user);
        userEvent.setEventType(type);
        userEvent.setPayload(payload);
        userEvent.setOccurredAt(java.time.Instant.now());

        em.persist(userEvent);
    }

    @Override
    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public Map<Long, Long> countPdfViews(Collection<Long> pdfIds) {
        if (pdfIds == null || pdfIds.isEmpty())
            return Map.of();

        logger.trace("Counting views for {} PDFs", pdfIds.size());

        List<Object[]> rows = em.createNativeQuery("""
                SELECT CAST(e.payload ->> 'pdfId' AS bigint) AS pdf_id, COUNT(*)
                FROM user_event e
                WHERE e.event_type = 'PDF_VIEWED'
                  AND CAST(e.payload ->> 'pdfId' AS bigint) IN (:pdfIds)
                GROUP BY 1
                """)
                .setParameter("pdfIds", pdfIds)
                .getResultList();

        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : rows)
            counts.put(((Number) row[0]).longValue(), ((Number) row[1]).longValue());
        return counts;
    }

    @Override
    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public List<Long> getTopViewedPdfIds(int limit, PdfKind kind) {
        logger.trace("Getting top {} most viewed PDFs", limit);

        List<Number> ids = em.createNativeQuery("""
                SELECT p.id
                FROM user_event e
                JOIN pdf p ON p.id = CAST(e.payload ->> 'pdfId' AS bigint)
                WHERE e.event_type = 'PDF_VIEWED'
                  AND p.kind = :kind
                GROUP BY p.id
                ORDER BY COUNT(*) DESC, MAX(e.occurred_at) DESC, p.id DESC
                LIMIT :limit
                """)
                .setParameter("kind", kind.name())
                .setParameter("limit", limit)
                .getResultList();

        return ids.stream().map(Number::longValue).toList();
    }

    @Override
    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public List<Long> getTopViewedPdfIdsByUser(long userAccountId, int limit, PdfKind kind) {
        logger.trace("Getting top {} most viewed PDFs for user {}", limit, userAccountId);

        List<Number> ids = em.createNativeQuery("""
                SELECT p.id
                FROM user_event e
                JOIN pdf p ON p.id = CAST(e.payload ->> 'pdfId' AS bigint)
                WHERE e.event_type = 'PDF_VIEWED'
                  AND e.user_id = :userId
                  AND p.kind = :kind
                GROUP BY p.id
                ORDER BY COUNT(*) DESC, MAX(e.occurred_at) DESC, p.id DESC
                LIMIT :limit
                """)
                .setParameter("kind", kind.name())
                .setParameter("userId", userAccountId)
                .setParameter("limit", limit)
                .getResultList();

        return ids.stream().map(Number::longValue).toList();
    }

    @Override
    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public Map<Long, Instant> getRecentPdfViewsByUser(long userAccountId, int limit, PdfKind kind) {
        logger.trace("Getting {} most recently viewed PDFs for user {}", limit, userAccountId);

        List<Object[]> rows = em.createNativeQuery("""
                SELECT p.id AS pdf_id, MAX(e.occurred_at) AS last_view
                FROM user_event e
                JOIN pdf p ON p.id = CAST(e.payload ->> 'pdfId' AS bigint)
                WHERE e.user_id = :userId
                  AND e.event_type = 'PDF_VIEWED'
                  AND p.kind = :kind
                GROUP BY p.id
                ORDER BY last_view DESC, p.id DESC
                LIMIT :limit
                """)
                .unwrap(NativeQuery.class)
                .addScalar("pdf_id", Long.class)
                .addScalar("last_view", Instant.class)
                .setParameter("kind", kind.name())
                .setParameter("userId", userAccountId)
                .setParameter("limit", limit)
                .getResultList();

        Map<Long, Instant> views = new LinkedHashMap<>();
        for (Object[] row : rows)
            views.put((Long) row[0], (Instant) row[1]);
        return views;
    }

    @Override
    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public Map<Long, Instant> getLastPdfViews(long userAccountId, Collection<Long> pdfIds) {
        if (pdfIds == null || pdfIds.isEmpty())
            return Map.of();

        logger.trace("Getting last views of user {} for {} PDFs", userAccountId, pdfIds.size());

        List<Object[]> rows = em.createNativeQuery("""
                SELECT CAST(e.payload ->> 'pdfId' AS bigint) AS pdf_id, MAX(e.occurred_at) AS last_view
                FROM user_event e
                WHERE e.user_id = :userId
                  AND e.event_type = 'PDF_VIEWED'
                  AND CAST(e.payload ->> 'pdfId' AS bigint) IN (:pdfIds)
                GROUP BY 1
                """)
                .unwrap(NativeQuery.class)
                .addScalar("pdf_id", Long.class)
                .addScalar("last_view", Instant.class)
                .setParameter("userId", userAccountId)
                .setParameterList("pdfIds", pdfIds)
                .getResultList();

        Map<Long, Instant> views = new HashMap<>();
        for (Object[] row : rows)
            views.put((Long) row[0], (Instant) row[1]);
        return views;
    }

    @Override
    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public Map<Long, Instant> getLastCheatSheetViews(long userAccountId, Collection<Long> cheatSheetIds) {
        if (cheatSheetIds == null || cheatSheetIds.isEmpty())
            return Map.of();

        logger.trace("Getting last views of user {} for {} cheat sheets", userAccountId, cheatSheetIds.size());

        List<Object[]> rows = em.createNativeQuery("""
                SELECT CAST(e.payload ->> 'cheatSheetId' AS bigint) AS cheat_sheet_id, MAX(e.occurred_at) AS last_view
                FROM user_event e
                WHERE e.user_id = :userId
                  AND e.event_type = 'CHEATSHEET_VIEWED'
                  AND CAST(e.payload ->> 'cheatSheetId' AS bigint) IN (:cheatSheetIds)
                GROUP BY 1
                """)
                .unwrap(NativeQuery.class)
                .addScalar("cheat_sheet_id", Long.class)
                .addScalar("last_view", Instant.class)
                .setParameter("userId", userAccountId)
                .setParameterList("cheatSheetIds", cheatSheetIds)
                .getResultList();

        Map<Long, Instant> views = new HashMap<>();
        for (Object[] row : rows)
            views.put((Long) row[0], (Instant) row[1]);
        return views;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasViewedPdf(long userAccountId, long pdfId) {
        logger.trace("Checking if user {} has viewed PDF {}", userAccountId, pdfId);

        return (Boolean) em.createNativeQuery("""
                SELECT EXISTS (
                    SELECT 1 FROM user_event e
                    WHERE e.user_id = :userId
                      AND e.event_type = 'PDF_VIEWED'
                      AND CAST(e.payload ->> 'pdfId' AS bigint) = :pdfId
                )
                """)
                .setParameter("userId", userAccountId)
                .setParameter("pdfId", pdfId)
                .getSingleResult();
    }
}
