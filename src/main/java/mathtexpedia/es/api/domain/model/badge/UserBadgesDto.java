package mathtexpedia.es.api.domain.model.badge;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class UserBadgesDto {

    @Schema(description = "Identificador interno del usuario", example = "42")
    private Long userId;

    @Schema(description = "Nivel del usuario, a partir de 1: 1 + puntos / pointsPerLevel", example = "3")
    private int level;

    @Schema(description = "Suma de los puntos de las insignias conseguidas", example = "135")
    private int points;

    @Schema(description = "Puntos que da cada nivel", example = "50")
    private int pointsPerLevel;

    @Schema(description = "Puntos que faltan para el siguiente nivel", example = "15")
    private int pointsToNextLevel;

    @Schema(description = "Insignias conseguidas")
    private int unlockedCount;

    @Schema(description = "Insignias del catálogo")
    private int totalCount;

    @Schema(description = "Todas las insignias del catálogo (conseguidas o no), en el orden del catálogo")
    private List<BadgeDto> badges;
}
