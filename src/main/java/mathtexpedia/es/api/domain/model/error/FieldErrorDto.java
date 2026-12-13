package mathtexpedia.es.api.domain.model.error;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Cuerpo de un 400 que se debe a un campo concreto de la petición")
public record FieldErrorDto(
        @Schema(description = "Campo que falla; los elementos de una lista llevan su índice", example = "toolSlugs[2]") String field,
        @Schema(description = "Qué le pasa", example = "must contain only lowercase letters, digits and hyphens") String message) {
}
