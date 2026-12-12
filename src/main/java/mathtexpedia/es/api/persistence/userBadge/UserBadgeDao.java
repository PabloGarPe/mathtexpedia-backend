package mathtexpedia.es.api.persistence.userBadge;

import mathtexpedia.es.api.domain.model.badge.Badge;
import mathtexpedia.es.api.persistence.GenericJPADao;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Repository
public class UserBadgeDao extends GenericJPADao implements UserBadgeDataService {

    @Override
    @Transactional(readOnly = true)
    public Map<Badge, Instant> getUnlockedAt(long userId) {
        logger.trace("Getting badges of user {}", userId);

        List<Object[]> rows = em.createQuery(
                "SELECT b.badge, b.unlockedAt FROM UserBadge b WHERE b.userAccount.id = :userId", Object[].class
        ).setParameter("userId", userId).getResultList();

        Map<Badge, Instant> unlocked = new EnumMap<>(Badge.class);
        for (Object[] row : rows)
            unlocked.put((Badge) row[0], (Instant) row[1]);
        return unlocked;
    }

    @Override
    @Transactional
    public void unlockIfAbsent(long userId, Collection<Badge> badges, Instant unlockedAt) {
        logger.trace("Unlocking badges {} for user {}", badges, userId);

        // Nativa por el ON CONFLICT: dos peticiones a la vez no deben romperse por la restricción única
        for (Badge badge : badges) {
            em.createNativeQuery("INSERT INTO user_badge (user_id, badge, unlocked_at) VALUES (:userId, :badge, :unlockedAt) ON CONFLICT DO NOTHING")
                    .setParameter("userId", userId)
                    .setParameter("badge", badge.name())
                    .setParameter("unlockedAt", Timestamp.from(unlockedAt))
                    .executeUpdate();
        }
    }
}
