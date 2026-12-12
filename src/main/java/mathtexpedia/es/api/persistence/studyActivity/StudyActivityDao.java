package mathtexpedia.es.api.persistence.studyActivity;

import mathtexpedia.es.api.persistence.GenericJPADao;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Repository
public class StudyActivityDao extends GenericJPADao implements StudyActivityDataService {

    static final String TIME_ZONE = "Europe/Madrid";

    /** Una fila (usuario, día) por cada intento de cuestionario y cada PDF abierto. */
    private static final String ACTIVITY = """
            SELECT a.user_id AS user_id, CAST(a.submitted_at AT TIME ZONE :tz AS date) AS day
            FROM quiz_attempt a
            UNION
            SELECT e.user_id, CAST(e.occurred_at AT TIME ZONE :tz AS date)
            FROM user_event e
            WHERE e.event_type = 'PDF_VIEWED' AND e.user_id IS NOT NULL
            """;

    @Override
    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public List<LocalDate> getStudyDays(long userId) {
        logger.trace("Getting study days of user {}", userId);

        List<Object> rows = em.createNativeQuery(
                        "SELECT DISTINCT day FROM (" + ACTIVITY + ") activity WHERE user_id = :userId ORDER BY day")
                .setParameter("tz", TIME_ZONE)
                .setParameter("userId", userId)
                .getResultList();

        return rows.stream().map(StudyActivityDao::toLocalDate).toList();
    }

    @Override
    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public Set<Long> getUserIdsWithStudyOn(LocalDate day) {
        logger.trace("Getting users with study activity on {}", day);

        List<Number> rows = em.createNativeQuery(
                        "SELECT DISTINCT user_id FROM (" + ACTIVITY + ") activity WHERE day = :day")
                .setParameter("tz", TIME_ZONE)
                .setParameter("day", Date.valueOf(day))
                .getResultList();

        Set<Long> ids = new HashSet<>();
        for (Number id : rows)
            ids.add(id.longValue());
        return ids;
    }

    private static LocalDate toLocalDate(Object value) {
        return value instanceof Date date ? date.toLocalDate() : LocalDate.parse(value.toString());
    }
}
