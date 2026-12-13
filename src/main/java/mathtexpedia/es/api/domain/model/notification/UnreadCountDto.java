package mathtexpedia.es.api.domain.model.notification;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.Map;

@Data
@AllArgsConstructor
public class UnreadCountDto {

    @Schema(description = "Número de notificaciones sin leer", example = "3")
    private long count;

    @Schema(description = "Sin leer por categoría (siempre vienen las tres, con 0 si no hay). La suma coincide con count",
            example = "{\"CONTENT\": 2, \"PERSONAL\": 1, \"SYSTEM\": 0}")
    private Map<NotificationCategory, Long> byCategory;
}
