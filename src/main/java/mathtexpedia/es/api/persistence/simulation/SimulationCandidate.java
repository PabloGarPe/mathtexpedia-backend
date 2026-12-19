package mathtexpedia.es.api.persistence.simulation;

/** Una pregunta que puede entrar en un simulacro y el tema (nulo si no tiene) de su cuestionario. */
public record SimulationCandidate(long questionId, Long subjectUnitId) {
}
