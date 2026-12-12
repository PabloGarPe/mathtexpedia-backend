package mathtexpedia.es.api.service.streak;

import mathtexpedia.es.api.domain.model.streak.StudyStreakDto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * Cuenta las rachas a partir de los días con actividad. La racha en curso sigue viva si el último día con actividad es
 * hoy o ayer: quien aún no ha estudiado hoy todavía puede mantenerla.
 */
public final class StudyStreakCalculator {

    private static final int CALENDAR_DAYS = 30;

    private StudyStreakCalculator() {}

    public static StudyStreakDto calculate(List<LocalDate> studyDays, LocalDate today) {
        TreeSet<LocalDate> days = new TreeSet<>(studyDays);

        int longest = 0;
        int run = 0;
        LocalDate previous = null;
        for (LocalDate day : days) {
            run = previous != null && previous.plusDays(1).equals(day) ? run + 1 : 1;
            longest = Math.max(longest, run);
            previous = day;
        }

        boolean studiedToday = days.contains(today);
        // Desde hoy (o ayer, si hoy aún no ha estudiado) hacia atrás hasta el primer día sin actividad
        LocalDate cursor = studiedToday ? today : today.minusDays(1);
        int current = 0;
        while (days.contains(cursor)) {
            current++;
            cursor = cursor.minusDays(1);
        }

        LocalDate calendarStart = today.minusDays(CALENDAR_DAYS - 1L);
        List<LocalDate> recent = new ArrayList<>(days.subSet(calendarStart, true, today, true));

        return new StudyStreakDto(current, longest, studiedToday, days.isEmpty() ? null : days.last(), today, recent);
    }
}
