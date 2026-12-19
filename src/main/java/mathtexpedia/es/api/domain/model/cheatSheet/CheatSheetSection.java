package mathtexpedia.es.api.domain.model.cheatSheet;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Sección de una chuleta: un título y sus bloques, en orden")
public record CheatSheetSection(
        @Schema(description = "Título de la sección (máximo 120 caracteres)", example = "Distribuciones discretas") String title,
        @Schema(description = "Bloques de la sección, en orden (de 1 a 30)") List<CheatSheetBlock> blocks) {
}
