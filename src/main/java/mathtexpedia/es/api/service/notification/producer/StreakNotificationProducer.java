package mathtexpedia.es.api.service.notification.producer;

import mathtexpedia.es.api.domain.model.notification.NotificationType;
import mathtexpedia.es.api.service.notification.Audience;
import mathtexpedia.es.api.service.notification.NotificationDispatcher;
import mathtexpedia.es.api.service.notification.NotificationRequest;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;

@Component
public class StreakNotificationProducer {

    private final NotificationDispatcher dispatcher;

    public StreakNotificationProducer(NotificationDispatcher dispatcher) {
        this.dispatcher = dispatcher;
    }

    public void sendReminder(long userId, int streak) {
        dispatcher.dispatch(new NotificationRequest(NotificationType.STUDY_STREAK_REMINDER, null, null,
                Map.of("streak", streak), Audience.users(Set.of(userId)), null, Set.of()));
    }
}
