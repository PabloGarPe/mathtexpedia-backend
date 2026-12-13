package mathtexpedia.es.api.domain.model.pdf;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import mathtexpedia.es.api.domain.model.access.AccessLevel;

import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class CreatePDFDto {

    @Schema(description = "Nombre único del PDF dentro del catálogo", example = "CDI: Tema 3 - Integrales")
    @NotBlank
    private String name;

    @Schema(description = "Identificador de la asignatura a la que pertenece el PDF")
    @NotNull
    private Long subjectId;

    @Schema(description = "Identificador de la unidad temática a la que pertenece el PDF. En caso de que el PDF sea general para toda la asignatura, este campo puede ser nulo.",
            nullable = true)
    private Long subjectUnitId;

    @Schema(description = "Descripción opcional del contenido del PDF")
    private String description;

    @Schema(description = "Quién puede ver el PDF completo. Por defecto REGISTERED", nullable = true)
    private AccessLevel accessLevel;

    @Schema(description = "Páginas de la vista previa pública (0 = sin vista previa). Nunca se muestra el documento entero. Por defecto 3",
            nullable = true, example = "3")
    @Min(0)
    @Max(20)
    private Integer previewPages;

    @Schema(description = "Resumen público de 2 a 4 frases (Markdown + LaTeX). Opcional", nullable = true)
    @Size(max = 2000)
    private String summary;

    @Schema(description = "Emails de los usuarios autores. El primero es el autor principal (obligatorio); el resto, coautores (opcionales)",
            example = "[\"autor@mathtexpedia.es\", \"coautor@mathtexpedia.es\"]")
    @NotEmpty
    private List<@NotBlank String> authorEmails;

    @Schema(description = "Palabras clave de la apunte para el buscador (opcional, solo admin). Se recortan, se descartan las vacías y se quitan los duplicados "
            + "sin distinguir mayúsculas ni tildes. Máximo 20 de 60 caracteres, si no 400. Son visibles en la API. En el alta, nulo o vacío la deja sin palabras clave.", nullable = true,
            example = "[\"PyE\", \"Estadística\"]")
    private List<String> keywords;

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("PDF [name=").append(name)
                .append(", description=").append(description)
                .append(", subjectId=").append(subjectId)
                .append(", authorEmails=").append(authorEmails);
        if (subjectUnitId != null) {
            sb.append(", subjectUnitId=").append(subjectUnitId);
        }
        sb.append("]");
        return sb.toString();
    }
}