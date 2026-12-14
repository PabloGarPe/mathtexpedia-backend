package mathtexpedia.es.api.domain.model.simulation;

import io.swagger.v3.oas.annotations.media.Schema;

/** Resultado de un tema dentro de un simulacro. También es el formato en que se guarda (jsonb). */
@Schema(description = "Resultado de un simulacro en un tema")
public record SimulationTopicResultDto(
        @Schema(description = "Tema. Nulo para las preguntas de cuestionarios sin tema", nullable = true) Long subjectUnitId,
        @Schema(description = "Nombre del tema. Nulo si no tiene tema", nullable = true) String subjectUnitName,
        @Schema(description = "Preguntas de este tema en el simulacro") int totalQuestions,
        @Schema(description = "Aciertos") int correctAnswers,
        @Schema(description = "Fallos") int incorrectAnswers,
        @Schema(description = "Sin responder") int unansweredQuestions) {
}
