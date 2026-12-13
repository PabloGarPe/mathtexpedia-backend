package mathtexpedia.es.api.domain.model.subject;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class UpdateSubjectDto {

    @Schema(description = "Nombre único de la asignatura dentro del catálogo", example = "Cálculo Diferencial e Integral")
    @NotBlank
    private String name;

    @Schema(description = "Descripción opcional de la asignatura")
    @Size(max = 500)
    private String description;

    @Schema(description = "Colocaciones de la asignatura en grados (opcional). En la edición, nulo conserva las colocaciones actuales y una lista (también vacía) las reemplaza todas", nullable = true)
    @Valid
    private List<SubjectPlacementDto> placements;

    @Schema(description = "Palabras clave de la asignatura para el buscador (opcional, solo admin). Se recortan, se descartan las vacías y se quitan los duplicados "
            + "sin distinguir mayúsculas ni tildes. Máximo 20 de 60 caracteres, si no 400. Son visibles en la API. En la edición, nulo conserva las actuales y una lista (también vacía) las reemplaza todas.", nullable = true,
            example = "[\"PyE\", \"Estadística\"]")
    private List<String> keywords;
}
