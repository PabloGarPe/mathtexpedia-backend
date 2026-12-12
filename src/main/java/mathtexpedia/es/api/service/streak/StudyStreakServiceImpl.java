package mathtexpedia.es.api.service.streak;

import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.streak.StudyStreakDto;
import mathtexpedia.es.api.domain.security.UserProfile;
import mathtexpedia.es.api.persistence.studyActivity.StudyActivityDataService;
import mathtexpedia.es.api.persistence.user.UserAccount;
import mathtexpedia.es.api.service.notification.producer.StreakNotificationProducer;
import mathtexpedia.es.api.service.userAccount.UserAccountService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.Set;

/**
 * Racha de estudio: días seguidos (hora de Madrid) con algún intento de cuestionario o algún PDF abierto.
 * Se calcula al consultarla a partir de lo ya registrado, así que cuenta también la actividad anterior a existir esta función.
 */
@Service
public class StudyStreakServiceImpl implements StudyStreakService {

    public static final ZoneId ZONE = ZoneId.of("Europe/Madrid");

    private final Logger logger = LoggerFactory.getLogger(StudyStreakServiceImpl.class);
    private final UserAccountService userAccountService;
    private final StudyActivityDataService studyActivityDataService;
    private final StreakNotificationProducer streakNotificationProducer;
    private final int reminderMinDays;

    public StudyStreakServiceImpl(UserAccountService userAccountService, StudyActivityDataService studyActivityDataService,
                                  StreakNotificationProducer streakNotificationProducer,
                                  @Value("${streaks.reminder.min-days:2}") int reminderMinDays) {
        this.userAccountService = userAccountService;
        this.studyActivityDataService = studyActivityDataService;
        this.streakNotificationProducer = streakNotificationProducer;
        this.reminderMinDays = reminderMinDays;
    }

    @Override
    public StudyStreakDto getMyStreak(UserProfile user) throws MathtexpediaUnauthorizedException {
        logger.info("Fetching study streak for userId: {}", user.getId());

        UserAccount account = userAccountService.getOrProvision(user);
        return StudyStreakCalculator.calculate(studyActivityDataService.getStudyDays(account.getId()), LocalDate.now(ZONE));
    }

    @Override
    public int sendReminders() {
        LocalDate today = LocalDate.now(ZONE);

        Set<Long> atRisk = new HashSet<>(studyActivityDataService.getUserIdsWithStudyOn(today.minusDays(1)));
        atRisk.removeAll(studyActivityDataService.getUserIdsWithStudyOn(today));

        int reminded = 0;
        for (Long userId : atRisk) {
            int streak = StudyStreakCalculator.calculate(studyActivityDataService.getStudyDays(userId), today).getCurrentStreak();
            if (streak >= reminderMinDays) {
                streakNotificationProducer.sendReminder(userId, streak);
                reminded++;
            }
        }

        logger.info("Study streak reminders sent to {} users ({} at risk)", reminded, atRisk.size());
        return reminded;
    }
}
