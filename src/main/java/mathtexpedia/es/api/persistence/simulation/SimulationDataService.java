package mathtexpedia.es.api.persistence.simulation;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SimulationDataService {

    /**
     * Preguntas de cuestionarios <b>visibles</b> de la asignatura que tienen una opción correcta.
     *
     * @param subjectUnitIds solo las de cuestionarios de esos temas; nulo o vacío = todas las de la asignatura
     */
    List<SimulationCandidate> getCandidates(long subjectId, List<Long> subjectUnitIds);

    Optional<Simulation> getByIdAndUserId(long id, long userId);

    /** Entregados de un usuario, del más reciente al más antiguo. */
    List<Simulation> getSubmittedByUserId(long userId, Long subjectId, int limit);

    /**
     * Mejor nota por asignatura entre los simulacros entregados <b>dentro de tiempo</b> del usuario. Las asignaturas sin
     * ninguno no aparecen.
     */
    List<SimulationBestScore> getBestScores(long userId, Collection<Long> subjectIds);

    Simulation create(Simulation simulation);

    Simulation update(Simulation simulation);

    void deleteBySubjectId(long subjectId);
}
