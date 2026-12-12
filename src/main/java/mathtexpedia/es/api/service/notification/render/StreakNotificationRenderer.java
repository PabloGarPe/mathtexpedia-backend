package mathtexpedia.es.api.service.notification.render;

import mathtexpedia.es.api.domain.model.notification.NotificationType;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;

@Component
public class StreakNotificationRenderer implements NotificationRenderer {

    @Override
    public Set<NotificationType> supportedTypes() {
        return Set.of(NotificationType.STUDY_STREAK_REMINDER);
    }

    @Override
    public RenderedNotification render(NotificationType type, Map<String, Object> payload) {
        String streak = text(payload, "streak");
        return RenderedNotification.of("Tu racha de " + streak + " días está en peligro",
                "Todavía no has estudiado hoy: haz un cuestionario o abre unos apuntes antes de que acabe el día para mantenerla.");
    }
}
