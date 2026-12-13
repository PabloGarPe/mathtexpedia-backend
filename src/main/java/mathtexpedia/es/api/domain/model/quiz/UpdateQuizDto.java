package mathtexpedia.es.api.domain.model.quiz;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class UpdateQuizDto {

    @Schema(description = "Nombre del cuestionario", example = "Cuestionario de Álgebra Lineal")
    @NotBlank
    @NotNull
    private String name;

    @Schema(description = "Descripción del cuestionario",
            example = "Cuestionario sobre operaciones con matrices",
            nullable = true)
    @Size(max = 500)
    private String description;

    @Schema(description = "Dificultad del cuestionario", example = "EASY|MEDIUM|HARD")
    @NotNull
    private Difficulty difficulty;

    @Schema(description = "Identificador de la asignatura a la que pertenece el cuestionario", example = "1")
    @NotNull
    private Long subjectId;

    @Schema(description = "Identificador del tema al que pertenece el cuestionario",
            example = "1",
            nullable = true)
    private Long subjectUnitId;

    @Schema(description = "Palabras clave de la cuestionario para el buscador (opcional, solo admin). Se recortan, se descartan las vacías y se quitan los duplicados "
            + "sin distinguir mayúsculas ni tildes. Máximo 20 de 60 caracteres, si no 400. Son visibles en la API. En la edición, nulo conserva las actuales y una lista (también vacía) las reemplaza todas.", nullable = true,
            example = "[\"PyE\", \"Estadística\"]")
    private List<String> keywords;
}
