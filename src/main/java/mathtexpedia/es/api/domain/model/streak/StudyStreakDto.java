package mathtexpedia.es.api.domain.model.streak;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@AllArgsConstructor
public class StudyStreakDto {

    @Schema(description = "Días seguidos con actividad de estudio. Sigue viva hasta el final del día de hoy aunque aún no se haya estudiado hoy: se rompe si ayer tampoco hubo actividad", example = "5")
    private int currentStreak;

    @Schema(description = "Racha más larga que ha tenido el usuario", example = "12")
    private int longestStreak;

    @Schema(description = "Si hoy (hora de Madrid) ya ha hecho algo que cuenta como estudio. Si es false y currentStreak > 0, la racha está en peligro")
    private boolean studiedToday;

    @Schema(description = "Último día con actividad; nulo si nunca ha estudiado", nullable = true, example = "2026-12-12")
    private LocalDate lastStudyDate;

    @Schema(description = "Hoy según la hora de Madrid, que es la que decide los días de la racha", example = "2026-12-12")
    private LocalDate today;

    @Schema(description = "Días con actividad de los últimos 30 (incluido hoy), de más antiguo a más reciente; sirve para pintar un calendario")
    private List<LocalDate> activeDaysLast30;
}
