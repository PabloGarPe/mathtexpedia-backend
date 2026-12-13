package mathtexpedia.es.api.domain.model.tool;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ToolUnitDto {

    @Schema(description = "Identificador del tema en el que está la herramienta")
    private Long subjectUnitId;

    @Schema(description = "Identificador de la asignatura del tema")
    private Long subjectId;

    @Schema(description = "Nombre del tema")
    private String name;

    @Schema(description = "Posición del tema dentro del orden de su asignatura")
    private int position;
}
