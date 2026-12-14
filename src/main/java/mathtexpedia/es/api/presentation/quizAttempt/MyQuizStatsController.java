package mathtexpedia.es.api.presentation.quizAttempt;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.quizAttempt.QuizUserStatsDto;
import mathtexpedia.es.api.domain.security.UserProfile;
import mathtexpedia.es.api.presentation.GenericController;
import mathtexpedia.es.api.service.quizAttempt.QuizAttemptService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Quiz Attempts", description = "Historial de intentos de cuestionarios del usuario autenticado")
@RestController
@RequestMapping("/me")
public class MyQuizStatsController extends GenericController {

    private final QuizAttemptService quizAttemptService;

    public MyQuizStatsController(QuizAttemptService quizAttemptService) {
        this.quizAttemptService = quizAttemptService;
    }

    @Operation(summary = "Mi estado en varios cuestionarios a la vez",
            description = "Para cada cuestionario que el usuario del token ha intentado: 'totalAttempts', 'bestScore' (sobre 10), 'averageScore', "
                    + "'completionRate', 'accuracyPercentage' (los mismos datos que GET /quiz/{id}/stats) y 'lastAttemptAt'. Del último "
                    + "intento al más antiguo. Los cuestionarios sin intentos no aparecen: el front los trata como pendientes. Sin parámetros "
                    + "devuelve todos los que ha intentado. Los cuestionarios ocultos solo salen para administradores")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estadísticas por cuestionario (puede estar vacía)"),
            @ApiResponse(responseCode = "400", description = "'subjectId' y 'quizIds' a la vez, más de 500 ids o ids no numéricos"),
            @ApiResponse(responseCode = "401", description = "Sin token válido o cuenta de usuario inactiva")
    })
    @GetMapping("/quiz-stats")
    public List<QuizUserStatsDto> getMyQuizStats(
            @Parameter(description = "Solo los cuestionarios de esta asignatura. No se puede combinar con 'quizIds'")
            @RequestParam(required = false) Long subjectId,
            @Parameter(description = "Solo estos cuestionarios, separados por comas (máximo 500). No se puede combinar con 'subjectId'. "
                    + "Vacío da una lista vacía", example = "58,59,60")
            @RequestParam(required = false) List<Long> quizIds,
            @AuthenticationPrincipal UserProfile user) throws MathtexpediaUnauthorizedException, MathtexpediaInvalidException {
        logger.debug("Called receive to get quiz stats of user {} (subject {})", user.getId(), subjectId);

        return quizAttemptService.getMyQuizStats(subjectId, quizIds, user);
    }
}
