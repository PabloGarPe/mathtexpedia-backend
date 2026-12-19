package mathtexpedia.es.api.domain.model.cheatSheet;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import mathtexpedia.es.api.domain.model.access.AccessLevel;

import java.util.List;

/**
 * Sin anotaciones de validación a propósito: las de Bean Validation devuelven un 400 vacío. El servicio valida
 * y responde con un cuerpo que dice qué campo falla (p. ej. {@code sections[2].blocks[0].content}).
 */
@Data
@Schema(description = "Chuleta a importar. Todos los fallos de validación devuelven 400 con { field, message }")
public class ImportCheatSheetDto {

    @Schema(description = "Asignatura de la chuleta (obligatoria)", example = "22")
    private Long subjectId;

    @Schema(description = "Tema de la chuleta. Sin tema, la chuleta es de toda la asignatura. Debe ser de la asignatura indicada", example = "105", nullable = true)
    private Long subjectUnitId;

    @Schema(description = "Título (obligatorio, máximo 120 caracteres)", example = "Variables aleatorias discretas")
    private String title;

    @Schema(description = "Descripción corta (opcional, máximo 500 caracteres)", example = "Lo imprescindible del tema 3", nullable = true)
    private String description;

    @Schema(description = "true para publicarla al importarla. Por defecto false: nace oculta", defaultValue = "false", nullable = true)
    private Boolean publish;

    @Schema(description = "Quién puede leerla entera. Por defecto REGISTERED", nullable = true)
    private AccessLevel accessLevel;

    @Schema(description = "Secciones en orden (de 1 a 20)")
    private List<CheatSheetSection> sections;
}
