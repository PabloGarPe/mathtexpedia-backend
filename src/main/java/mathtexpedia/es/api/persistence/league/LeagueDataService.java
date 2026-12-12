package mathtexpedia.es.api.persistence.league;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public interface LeagueDataService {

    /**
     * Mejor puntuación ponderada de cada usuario en cada cuestionario visible de la asignatura, con intentos entre {@code from}
     * (inclusive) y {@code to} (exclusive). Solo usuarios activos con username que participan en las clasificaciones.
     */
    List<LeagueBestScoreRow> getBestScores(long subjectId, Instant from, Instant to);

    /** Asignaturas con algún intento en cuestionarios visibles en el periodo (participen o no sus usuarios). */
    List<Long> getSubjectIdsWithAttempts(Instant from, Instant to);

    boolean hasResults(long subjectId, LocalDate month);

    void saveResult(long subjectId, LocalDate month, long userId, int place, double score);
}
