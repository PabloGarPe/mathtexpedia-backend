package mathtexpedia.es.api.domain.model.quiz;

import com.fasterxml.jackson.annotation.JsonUnwrapped;
import io.swagger.v3.oas.annotations.media.Schema;

/** Ficha de un cuestionario: los campos de {@link QuizDto} más el número de preguntas, sin las preguntas. */
public record QuizDetailDto(
        @JsonUnwrapped QuizDto quiz,
        @Schema(description = "Número de preguntas del cuestionario", example = "10") long questionCount) {
}
