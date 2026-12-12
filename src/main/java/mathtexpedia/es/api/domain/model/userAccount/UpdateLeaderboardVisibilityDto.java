package mathtexpedia.es.api.domain.model.userAccount;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateLeaderboardVisibilityDto {

    @Schema(description = "true para aparecer con tu username en las clasificaciones, false para dejar de aparecer. Para apuntarse hace falta tener username", example = "true")
    @NotNull
    private Boolean visible;
}
