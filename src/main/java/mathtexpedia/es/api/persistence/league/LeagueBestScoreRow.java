package mathtexpedia.es.api.persistence.league;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Instant;

/** La mejor puntuación ponderada de un usuario en un cuestionario dentro de un periodo. */
@Data
@AllArgsConstructor
public class LeagueBestScoreRow {
    private Long userId;
    private String username;
    private Instant avatarUpdatedAt;
    private Long quizId;
    private Double bestAdjustedScore;
}
