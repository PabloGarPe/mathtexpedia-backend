package mathtexpedia.es.api.domain.model.subject;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class SubjectDto {

    @Schema(description = "Identificador interno de la asignatura", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Schema(description = "Nombre único de la asignatura")
    private String name;

    @Schema(description = "Descripción opcional de la asignatura")
    private String description;

    @Schema(description = "Palabras clave de la asignatura para el buscador (abreviaturas, variantes, profesores…). La web no las muestra, "
            + "pero van en la respuesta de la API y las puede ver cualquiera. Lista vacía si no tiene")
    private List<String> keywords;
}
