package mathtexpedia.es.api.presentation.quizAttempt;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.quizAttempt.QuizAttemptResultDto;
import mathtexpedia.es.api.domain.model.quizAttempt.ReviewMode;
import mathtexpedia.es.api.domain.model.quizAttempt.ReviewQuestionDto;
import mathtexpedia.es.api.domain.model.quizAttempt.SubmitQuizAttemptDto;
import mathtexpedia.es.api.domain.model.quizAttempt.QuizAttemptDto;
import mathtexpedia.es.api.domain.model.quizAttempt.QuizAttemptStatsDto;
import mathtexpedia.es.api.domain.security.UserProfile;
import mathtexpedia.es.api.presentation.GenericController;
import mathtexpedia.es.api.service.quizAttempt.QuizAttemptService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Quiz Attempts", description = "Historial de intentos de cuestionarios del usuario autenticado")
@RestController
@RequestMapping("/attempts")
public class QuizAttemptController extends GenericController {

    private final QuizAttemptService quizAttemptService;

    public QuizAttemptController(QuizAttemptService quizAttemptService) {
        super();
        this.quizAttemptService = quizAttemptService;
    }

    @Operation(summary = "Seleccionar mis intentos de quizzes", description = "Obtiene los intentos de cuestionarios del usuario autenticado")
    @ApiResponse(responseCode = "200", description = "Lista de intentos de cuestionarios del usuario autenticado")
    @ApiResponse(responseCode = "401", description = "Usuario no autenticado")
    @GetMapping
    public Page<QuizAttemptDto> getMyAttempts(
            Pageable pageable,
            @AuthenticationPrincipal UserProfile user) throws MathtexpediaUnauthorizedException {
        logger.trace("Called getMyAttempts with pageable: {} and user: {}", pageable, user);

        return quizAttemptService.getMyAttempts(user, pageable);
    }

    @Operation(summary = "Obtener mis estadísticas de cuestionarios", description = "Estadísticas agregadas de todos los intentos del usuario autenticado")
    @ApiResponse(responseCode = "200", description = "Estadísticas del usuario autenticado")
    @ApiResponse(responseCode = "401", description = "Usuario no autenticado")
    @GetMapping("/stats")
    public QuizAttemptStatsDto getMyStats(@AuthenticationPrincipal UserProfile user) throws MathtexpediaUnauthorizedException {
        logger.trace("Called getMyStats with user: {}", user);

        return quizAttemptService.getMyStats(user);
    }

    @Operation(summary = "Obtener preguntas para repasar mis fallos",
            description = "Preguntas que el usuario autenticado ha respondido mal en cuestionarios visibles (las no respondidas no cuentan como fallo). Con subjectId, solo las de esa asignatura; sin él, de todas. " +
                    "mode=MOST_FAILED (por defecto) devuelve primero las más falladas; mode=ANY_FAILED, una selección aleatoria de las falladas alguna vez. Cada pregunta trae el cuestionario del que viene (quizId y quizName). Lista vacía si no hay fallos. Para corregirlo usar POST /attempts/review")
    @ApiResponse(responseCode = "200", description = "Preguntas a repasar, sin la opción correcta")
    @ApiResponse(responseCode = "401", description = "Usuario no autenticado")
    @GetMapping("/review")
    public List<ReviewQuestionDto> getReviewQuestions(
            @Parameter(description = "ID de la asignatura; si se omite, se repasan los fallos de todas")
            @RequestParam(required = false) Long subjectId,
            @Parameter(description = "Criterio de selección de las preguntas")
            @RequestParam(defaultValue = "MOST_FAILED") ReviewMode mode,
            @Parameter(description = "Máximo de preguntas (entre 1 y 50)")
            @RequestParam(defaultValue = "10") int limit,
            @AuthenticationPrincipal UserProfile user) throws MathtexpediaUnauthorizedException {
        logger.trace("Called getReviewQuestions with subjectId: {}, mode: {}, limit: {} and user: {}", subjectId, mode, limit, user);

        return quizAttemptService.getReviewQuestions(subjectId, mode, limit, user);
    }

    @Operation(summary = "Corregir un repaso de fallos",
            description = "Corrige las respuestas de un repaso (entre 1 y 50 preguntas de cuestionarios visibles) con la misma nota sobre 10 que un cuestionario. " +
                    "No se guarda como intento, así que no cuenta para el ranking ni para las estadísticas, y id, attemptNumber y adjustedScore de la respuesta no tienen significado (0 o nulos)")
    @ApiResponse(responseCode = "200", description = "Repaso corregido")
    @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos")
    @ApiResponse(responseCode = "401", description = "Usuario no autenticado")
    @ApiResponse(responseCode = "404", description = "Alguna pregunta no existe o es de un cuestionario oculto")
    @PostMapping("/review")
    public QuizAttemptResultDto submitReview(
            @RequestBody @Valid SubmitQuizAttemptDto dto,
            @AuthenticationPrincipal UserProfile user) throws MathtexpediaNotFoundException, MathtexpediaInvalidException, MathtexpediaUnauthorizedException {
        logger.trace("Called submitReview with dto: {} and user: {}", dto, user);

        return quizAttemptService.submitReview(dto, user);
    }
}
