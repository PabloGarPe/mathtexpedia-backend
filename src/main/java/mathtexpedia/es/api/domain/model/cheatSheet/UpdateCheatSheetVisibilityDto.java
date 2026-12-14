package mathtexpedia.es.api.domain.model.cheatSheet;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateCheatSheetVisibilityDto {

    @Schema(description = "true para publicar la chuleta, false para ocultarla", example = "true")
    @NotNull
    private Boolean visible;
}
