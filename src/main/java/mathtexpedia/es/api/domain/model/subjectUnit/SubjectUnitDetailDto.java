package mathtexpedia.es.api.domain.model.subjectUnit;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/** Tema con las herramientas que cuelgan de él. {@link SubjectUnitDto} no las incluye porque va embebido en los DTOs de PDFs y cuestionarios. */
@Data
@AllArgsConstructor
public class SubjectUnitDetailDto {

    @Schema(description = "Identificador interno del tema", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Schema(description = "Nombre del tema")
    private String name;

    @Schema(description = "Posición del tema dentro del orden de la asignatura")
    private int position;

    @Schema(description = "Slugs de las herramientas del frontend vinculadas al tema, en su orden. El backend no conoce las herramientas: "
            + "el frontend resuelve el slug y descarta los que no conozca. Lista vacía si no tiene", example = "[\"distribucion-normal\", \"distribucion-t\"]")
    private List<String> tools;
}
