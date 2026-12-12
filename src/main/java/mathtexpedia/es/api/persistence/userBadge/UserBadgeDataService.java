package mathtexpedia.es.api.persistence.userBadge;

import mathtexpedia.es.api.domain.model.badge.Badge;

import java.time.Instant;
import java.util.Collection;
import java.util.Map;

public interface UserBadgeDataService {

    /** Insignias del usuario con la fecha en que se consiguieron. */
    Map<Badge, Instant> getUnlockedAt(long userId);

    /** Guarda las insignias que aún no tiene. Es seguro con peticiones concurrentes: la que llegue segunda no hace nada. */
    void unlockIfAbsent(long userId, Collection<Badge> badges, Instant unlockedAt);
}
