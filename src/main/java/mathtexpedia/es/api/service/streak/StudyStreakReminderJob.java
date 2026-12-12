package mathtexpedia.es.api.service.streak;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Cada tarde avisa a quien tiene una racha en peligro. Una sola vez al día y una sola instancia: no deduplica, así
 * que dos instancias de la aplicación enviarían el aviso dos veces.
 */
@Component
public class StudyStreakReminderJob {

    private static final Logger logger = LoggerFactory.getLogger(StudyStreakReminderJob.class);

    private final StudyStreakService studyStreakService;

    public StudyStreakReminderJob(StudyStreakService studyStreakService) {
        this.studyStreakService = studyStreakService;
    }

    @Scheduled(cron = "${streaks.reminder.cron:0 0 19 * * *}", zone = "Europe/Madrid")
    public void remind() {
        try {
            studyStreakService.sendReminders();
        } catch (RuntimeException e) {
            logger.error("Error sending study streak reminders", e);
        }
    }
}
