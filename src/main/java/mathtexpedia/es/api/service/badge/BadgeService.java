package mathtexpedia.es.api.service.badge;

import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.badge.UserBadgesDto;
import mathtexpedia.es.api.domain.security.UserProfile;

public interface BadgeService {

    UserBadgesDto getMyBadges(UserProfile user) throws MathtexpediaUnauthorizedException;

    UserBadgesDto getBadgesOfUser(long userId) throws MathtexpediaNotFoundException;
}
