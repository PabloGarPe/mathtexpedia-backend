package mathtexpedia.es.api.service.streak;

import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.streak.StudyStreakDto;
import mathtexpedia.es.api.domain.security.UserProfile;

public interface StudyStreakService {

    StudyStreakDto getMyStreak(UserProfile user) throws MathtexpediaUnauthorizedException;

    /** Avisa a quien tenía racha y hoy aún no ha estudiado. Devuelve a cuántos usuarios se les ha avisado. */
    int sendReminders();
}
