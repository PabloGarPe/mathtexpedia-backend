package mathtexpedia.es.api.domain.model.subjectUnit;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/** Sin anotaciones de validación a propósito: el servicio valida y devuelve un 400 con cuerpo que dice qué campo falla. */
@Data
public class SetSubjectUnitToolsDto {

    @Schema(description = "Slugs de las herramientas del tema, en el orden en que se mostrarán. Reemplaza la lista actual; una lista vacía quita todas. "
            + "Obligatorio. Cada slug: de 1 a 80 caracteres, solo minúsculas, dígitos y guiones, sin repetidos. Máximo 30 por tema",
            example = "[\"distribucion-normal\", \"distribucion-t\"]")
    private List<String> toolSlugs;
}
