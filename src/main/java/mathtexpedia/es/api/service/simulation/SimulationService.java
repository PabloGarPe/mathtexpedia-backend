package mathtexpedia.es.api.service.simulation;

import mathtexpedia.es.api.domain.exception.MathtexpediaConflictException;
import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.quizAttempt.SubmitQuizAttemptDto;
import mathtexpedia.es.api.domain.model.simulation.SimulationResultDto;
import mathtexpedia.es.api.domain.model.simulation.SimulationStartDto;
import mathtexpedia.es.api.domain.model.simulation.SimulationSummaryDto;
import mathtexpedia.es.api.domain.model.simulation.StartSimulationDto;
import mathtexpedia.es.api.domain.security.UserProfile;

import java.util.List;

public interface SimulationService {

    int MIN_QUESTIONS = 10;
    int MAX_QUESTIONS = 50;
    int MAX_TIME_LIMIT_MINUTES = 180;

    /** Segundos de margen tras {@code expiresAt} para entregar sin quedar fuera de tiempo (red, reloj). */
    int GRACE_SECONDS = 30;

    /** Máximo de simulacros del historial. */
    int HISTORY_LIMIT = 100;

    /**
     * Elige las preguntas y guarda el simulacro. 400 con { field, message } si la petición no es válida o no hay preguntas
     * visibles suficientes; 404 si la asignatura no existe.
     */
    SimulationStartDto start(StartSimulationDto dto, UserProfile user)
            throws MathtexpediaInvalidException, MathtexpediaNotFoundException, MathtexpediaUnauthorizedException;

    /**
     * Corrige el simulacro. Pasado {@code expiresAt} (más {@link #GRACE_SECONDS}) se corrige igual con {@code outOfTime}.
     * 404 si no es del usuario; 409 si ya se entregó.
     */
    SimulationResultDto submit(long simulationId, SubmitQuizAttemptDto dto, UserProfile user)
            throws MathtexpediaNotFoundException, MathtexpediaConflictException, MathtexpediaUnauthorizedException;

    /** Simulacros entregados del usuario, del más reciente al más antiguo. */
    List<SimulationSummaryDto> getMySimulations(Long subjectId, UserProfile user) throws MathtexpediaUnauthorizedException;
}
