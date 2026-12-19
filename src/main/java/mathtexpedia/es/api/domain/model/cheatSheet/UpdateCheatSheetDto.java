package mathtexpedia.es.api.domain.model.cheatSheet;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import mathtexpedia.es.api.domain.model.access.AccessLevel;

import java.util.List;

/** Reemplaza la chuleta entera. Misma validación (y mismos 400 con cuerpo) que {@link ImportCheatSheetDto}. */
@Data
@Schema(description = "Nuevo contenido de la chuleta; sustituye al anterior por completo. No cambia la visibilidad")
public class UpdateCheatSheetDto {

    @Schema(description = "Asignatura de la chuleta (obligatoria)", example = "22")
    private Long subjectId;

    @Schema(description = "Tema de la chuleta. Nulo = de toda la asignatura", example = "105", nullable = true)
    private Long subjectUnitId;

    @Schema(description = "Título (obligatorio, máximo 120 caracteres)")
    private String title;

    @Schema(description = "Descripción corta (opcional, máximo 500 caracteres)", nullable = true)
    private String description;

    @Schema(description = "Quién puede leerla entera. Nulo conserva el actual", nullable = true)
    private AccessLevel accessLevel;

    @Schema(description = "Secciones en orden (de 1 a 20)")
    private List<CheatSheetSection> sections;
}
