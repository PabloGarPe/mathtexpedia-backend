package mathtexpedia.es.api.persistence.simulation;

import java.time.Instant;

/** Mejor nota (sobre 10) de un usuario en los simulacros entregados de una asignatura, y cuándo entregó el último. */
public record SimulationBestScore(Long subjectId, Double bestScore, Instant lastSubmittedAt) {}
