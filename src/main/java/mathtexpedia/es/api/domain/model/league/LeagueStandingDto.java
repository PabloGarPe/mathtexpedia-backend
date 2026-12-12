package mathtexpedia.es.api.domain.model.league;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Instant;

@Data
@AllArgsConstructor
public class LeagueStandingDto {

    @Schema(description = "Mes de la liga (yyyy-MM, hora de Madrid)", example = "2026-11")
    private String month;

    @Schema(description = "Cuándo empieza el mes (inclusive)")
    private Instant startsAt;

    @Schema(description = "Cuándo termina el mes y se reinicia la liga (exclusive)")
    private Instant endsAt;

    @Schema(description = "Si el usuario ha elegido aparecer en las clasificaciones (PUT /me/leaderboard). Si es false, rank y score van a nulo y no aparece en la liga")
    private boolean participating;

    @Schema(description = "Puesto del usuario en la liga del mes. Nulo si no participa o aún no tiene intentos ese mes", nullable = true, example = "3")
    private Integer rank;

    @Schema(description = "Puntos del usuario en el mes. Nulo si no participa", nullable = true, example = "17.25")
    private Double score;

    @Schema(description = "Cuestionarios distintos con intento en el mes. Nulo si no participa", nullable = true, example = "2")
    private Integer quizzesCount;

    @Schema(description = "Usuarios que aparecen en la liga ese mes", example = "12")
    private int totalParticipants;
}
