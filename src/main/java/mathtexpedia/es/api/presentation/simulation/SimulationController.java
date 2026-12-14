package mathtexpedia.es.api.presentation.simulation;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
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
import mathtexpedia.es.api.presentation.GenericController;
import mathtexpedia.es.api.service.simulation.SimulationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Simulacros", description = "Exámenes cronometrados con preguntas de varios cuestionarios de una asignatura. Requieren sesión; "
        + "no cuentan para las clasificaciones ni para las estadísticas por pregunta")
@RestController
@RequestMapping("/simulation")
public class SimulationController extends GenericController {

    private final SimulationService simulationService;

    public SimulationController(SimulationService simulationService) {
        this.simulationService = simulationService;
    }

    @Operation(summary = "Empieza un simulacro",
            description = "Elige 'questionCount' (10 a 50) preguntas al azar de los cuestionarios VISIBLES de la asignatura (o de los temas indicados), "
                    + "repartidas entre los temas en proporción a las preguntas que tiene cada uno, y las devuelve sin respuestas correctas ni "
                    + "explicaciones, como GET /quiz/{id}/attempt. El servidor guarda qué preguntas se sirvieron y cuándo caduca "
                    + "('expiresAt', nulo si no se manda 'timeLimitMinutes'). Cualquier error de validación devuelve 400 con { field, message }; "
                    + "también si no hay tantas preguntas visibles como se piden")
    @ApiResponse(responseCode = "201", description = "Simulacro creado")
    @ApiResponse(responseCode = "400", description = "Datos inválidos; el cuerpo dice qué campo")
    @ApiResponse(responseCode = "401", description = "No autenticado")
    @ApiResponse(responseCode = "404", description = "No existe la asignatura")
    @PostMapping
    public ResponseEntity<SimulationStartDto> start(
            @RequestBody StartSimulationDto dto,
            @AuthenticationPrincipal UserProfile user)
            throws MathtexpediaInvalidException, MathtexpediaNotFoundException, MathtexpediaUnauthorizedException {
        logger.debug("Called start simulation with dto: {} and user: {}", dto, user);

        return ResponseEntity.status(HttpStatus.CREATED).body(simulationService.start(dto, user));
    }

    @Operation(summary = "Entrega un simulacro",
            description = "Mismo formato de respuestas que POST /quiz/{id}/submit. Se corrige en el servidor y devuelve la nota sobre 10, "
                    + "los aciertos por tema y la corrección de cada pregunta con su explicación. Si llega pasado 'expiresAt' más 30 s de margen "
                    + "se corrige igual con 'outOfTime': true. Solo se puede entregar una vez. Las respuestas a preguntas que no se sirvieron se ignoran")
    @ApiResponse(responseCode = "200", description = "Simulacro corregido")
    @ApiResponse(responseCode = "401", description = "No autenticado")
    @ApiResponse(responseCode = "404", description = "No existe el simulacro o no es del usuario")
    @ApiResponse(responseCode = "409", description = "El simulacro ya se entregó")
    @PostMapping("/{id}/submit")
    public SimulationResultDto submit(
            @Parameter(description = "Id del simulacro", required = true) @PathVariable long id,
            @RequestBody SubmitQuizAttemptDto dto,
            @AuthenticationPrincipal UserProfile user)
            throws MathtexpediaNotFoundException, MathtexpediaConflictException, MathtexpediaUnauthorizedException {
        logger.debug("Called submit simulation {} by user {}", id, user);

        return simulationService.submit(id, dto, user);
    }

    @Operation(summary = "Mi historial de simulacros",
            description = "Simulacros entregados del usuario, del más reciente al más antiguo (máximo 100), con fecha, nota y desglose por tema. "
                    + "Con subjectId, solo los de esa asignatura. Los empezados y no entregados no aparecen")
    @ApiResponse(responseCode = "200", description = "Historial (vacío si no hay)")
    @ApiResponse(responseCode = "401", description = "No autenticado")
    @GetMapping("/me")
    public List<SimulationSummaryDto> getMySimulations(
            @Parameter(description = "Solo los de esa asignatura") @RequestParam(required = false) Long subjectId,
            @AuthenticationPrincipal UserProfile user) throws MathtexpediaUnauthorizedException {
        return simulationService.getMySimulations(subjectId, user);
    }
}
