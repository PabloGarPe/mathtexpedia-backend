package mathtexpedia.es.api.domain.model.league;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Instant;

@Data
@AllArgsConstructor
public class LeagueEntryDto {

    @Schema(description = "Identificador interno del usuario; sirve para pedir su foto en GET /users/{id}/avatar")
    private Long userId;

    @Schema(description = "Nombre público (username) del usuario", example = "ada_lovelace")
    private String username;

    @Schema(description = "Si el usuario tiene foto de perfil")
    private boolean hasAvatar;

    @Schema(description = "Versión de la foto (cuándo se cambió); clave de caché. Nulo si no tiene", nullable = true)
    private Instant avatarUpdatedAt;

    @Schema(description = "Puntos del mes: suma, por cuestionario de la asignatura, de la mejor puntuación ponderada (adjustedScore) del mes", example = "23.5")
    private double score;

    @Schema(description = "Cuestionarios distintos de la asignatura con algún intento en el mes", example = "4")
    private int quizzesCount;

    @Schema(description = "Puesto en la liga, desde 1. Los empates se desempatan por más cuestionarios y, después, por antigüedad de la cuenta", example = "1")
    private int rank;
}
