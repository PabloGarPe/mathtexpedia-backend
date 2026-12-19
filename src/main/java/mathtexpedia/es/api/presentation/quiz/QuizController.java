package mathtexpedia.es.api.presentation.quiz;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mathtexpedia.es.api.domain.exception.MathtexpediaConflictException;
import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.question.QuestionDto;
import mathtexpedia.es.api.domain.model.quiz.CreateQuizDto;
import mathtexpedia.es.api.domain.model.quiz.ImportQuestionsDto;
import mathtexpedia.es.api.domain.model.quiz.QuizDto;
import mathtexpedia.es.api.domain.model.quiz.QuizExportableDto;
import mathtexpedia.es.api.domain.model.quiz.QuizForAttemptDto;
import mathtexpedia.es.api.domain.model.quiz.UpdateQuizDto;
import mathtexpedia.es.api.domain.model.quiz.UpdateQuizVisibilityDto;
import mathtexpedia.es.api.domain.model.questionStats.QuestionStatsDto;
import mathtexpedia.es.api.domain.model.quizAttempt.*;
import mathtexpedia.es.api.domain.security.UserProfile;
import mathtexpedia.es.api.presentation.GenericController;
import mathtexpedia.es.api.service.question.QuestionService;
import mathtexpedia.es.api.service.questionStats.QuestionStatsService;
import mathtexpedia.es.api.service.quiz.QuizService;
import mathtexpedia.es.api.service.quizAttempt.QuizAttemptService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@Tag(name = "Quiz", description = "Gestión de cuestionarios y preguntas; crear/borrar/actualizar requiere rol ADMIN")
@RestController
@RequestMapping("/quiz")
public class QuizController extends GenericController {

    private final QuizService quizService;
    private final QuestionService questionService;
    private final QuizAttemptService quizAttemptService;
    private final QuestionStatsService questionStatsService;

    public QuizController(QuizService quizService, QuestionService questionService, QuizAttemptService quizAttemptService, QuestionStatsService questionStatsService) {
        this.quizService = quizService;
        this.questionService = questionService;
        this.quizAttemptService = quizAttemptService;
        this.questionStatsService = questionStatsService;
    }

    @Operation(summary = "Lista todos los cuestionarios",
            description = "Requiere autenticación, pero no requiere rol ADMIN. Para un administrador incluye también los cuestionarios ocultos "
                    + "(es lo que necesita el panel de administración para poder publicarlos); para el resto, solo los visibles. "
                    + "El listado público GET /public/quiz nunca incluye los ocultos")
    @ApiResponse(responseCode = "200", description = "Lista de cuestionarios con el número de intentos de cada uno")
    @ApiResponse(responseCode = "401", description = "No autenticado")
    @GetMapping
    public ResponseEntity<List<QuizDto>> getAllQuizzes(@AuthenticationPrincipal UserProfile user) {
        logger.debug("Called getAllQuizzes by user: {}", user);

        return ResponseEntity.ok(quizService.getQuizzes(isAdmin(user)));
    }

    @Operation(summary = "Cuestionarios nuevos o actualizados de las asignaturas a las que estoy suscrito",
            description = "Como GET /public/quiz/recent pero solo de las asignaturas suscritas, del más reciente al más antiguo. "
                    + "Lista vacía si el usuario no tiene suscripciones. Los ocultos solo se incluyen para administradores")
    @ApiResponse(responseCode = "200", description = "Lista de cuestionarios (puede estar vacía)")
    @ApiResponse(responseCode = "401", description = "No autenticado")
    @GetMapping("/recent/subscribed")
    public ResponseEntity<List<QuizDto>> getRecentSubscribedQuizzes(
            @Parameter(description = "Máximo de cuestionarios a devolver (por defecto 10, máximo 20)")
            @RequestParam(required = false) Integer limit,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaUnauthorizedException {
        logger.debug("Called getRecentSubscribedQuizzes by user: {}", user);

        return ResponseEntity.ok(quizService.getRecentQuizzesForSubscriber(user, limit, isAdmin(user)));
    }

    @Operation(summary = "Obtiene un cuestionario por su ID",
            description = "Requiere autenticación, pero no requiere rol ADMIN. Si el cuestionario está oculto, solo lo ve un administrador (404 para el resto)")
    @GetMapping("/{id}")
    public ResponseEntity<QuizDto> getQuiz(
            @Parameter(description = "ID del cuestionario", required = true)
            @PathVariable long id,
            @AuthenticationPrincipal UserProfile user
    ) {
        logger.debug("Called getQuiz with id: {}", id);

        Optional<QuizDto> quizDto = quizService.getQuiz(id, isAdmin(user));
        return quizDto.map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Crea un nuevo cuestionario",
            description = "Se crea OCULTO (visible = false), porque se rellena pregunta a pregunta. Para publicarlo hay que usar PATCH /quiz/{id}/visibility. Requiere rol ADMIN")
    @ApiResponse(responseCode = "201", description = "Cuestionario creado correctamente")
    @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos")
    @ApiResponse(responseCode = "401", description = "No autorizado")
    @ApiResponse(responseCode = "404", description = "No existe ninguna asignatura o unidad de asignatura con el ID proporcionado")
    @ApiResponse(responseCode = "409", description = "Conflicto al crear el cuestionario")
    @PostMapping("/create")
    public ResponseEntity<QuizDto> createQuiz(
            @Parameter(description="Datos del cuestionario a crear", required = true)
            @RequestBody @Valid CreateQuizDto dto,
            @AuthenticationPrincipal UserProfile user
            ) throws MathtexpediaConflictException, MathtexpediaInvalidException, MathtexpediaNotFoundException, MathtexpediaUnauthorizedException {
        logger.debug("Called createQuiz with dto: {}", dto);

        checkIfAdmin(user);

        QuizDto createdQuiz = quizService.create(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdQuiz);
    }

    @Operation(summary = "Elimina un cuestionario y sus preguntas asociadas por su ID", description = "Requiere rol ADMIN")
    @ApiResponse(responseCode = "204", description = "Cuestionario eliminado correctamente")
    @ApiResponse(responseCode = "401", description = "No autorizado")
    @ApiResponse(responseCode = "404", description = "No existe ningún cuestionario con el ID proporcionado")
    @DeleteMapping("/delete/{id}")
    public ResponseEntity<Void> deleteQuiz(
            @Parameter(description = "ID del cuestionario a eliminar", required = true)
            @PathVariable long id,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaUnauthorizedException, MathtexpediaNotFoundException {
        logger.debug("Called deleteQuiz with id: {}", id);

        checkIfAdmin(user);

        quizService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Publica u oculta un cuestionario",
            description = "Los cuestionarios ocultos solo los ve un administrador. Publicar uno sin preguntas es un error (400). "
                    + "La primera vez que se publica se notifica a los usuarios; ocultarlo y publicarlo de nuevo no vuelve a notificar. Requiere rol ADMIN")
    @ApiResponse(responseCode = "200", description = "Visibilidad actualizada (también si ya estaba en ese estado)")
    @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos o el cuestionario no tiene preguntas")
    @ApiResponse(responseCode = "401", description = "No autorizado")
    @ApiResponse(responseCode = "404", description = "No existe ningún cuestionario con el ID proporcionado")
    @PatchMapping("/{id}/visibility")
    public ResponseEntity<QuizDto> updateQuizVisibility(
            @Parameter(description = "ID del cuestionario", required = true)
            @PathVariable long id,
            @RequestBody @Valid UpdateQuizVisibilityDto dto,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaUnauthorizedException, MathtexpediaInvalidException, MathtexpediaNotFoundException {
        logger.debug("Called updateQuizVisibility with id: {} and dto: {}", id, dto);

        checkIfAdmin(user);

        return ResponseEntity.ok(quizService.setVisibility(id, dto.getVisible()));
    }

    @Operation(summary = "Actualiza un cuestionario por su ID", description = "Requiere rol ADMIN")
    @ApiResponse(responseCode = "200", description = "Cuestionario actualizado correctamente")
    @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos")
    @ApiResponse(responseCode = "401", description = "No autorizado")
    @ApiResponse(responseCode = "404", description = "No existe ningún cuestionario con el ID proporcionado")
    @ApiResponse(responseCode = "409", description = "Conflicto al actualizar el cuestionario")
    @PutMapping("/update/{id}")
    public ResponseEntity<QuizDto> updateQuiz(
            @Parameter(description = "ID del cuestionario a actualizar", required = true)
            @PathVariable long id,
            @Parameter(description = "Datos del cuestionario a actualizar", required = true)
            @RequestBody @Valid UpdateQuizDto dto,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaUnauthorizedException, MathtexpediaConflictException, MathtexpediaInvalidException, MathtexpediaNotFoundException {
        logger.debug("Called updateQuiz with id: {} and dto: {}", id, dto);

        checkIfAdmin(user);

        QuizDto updatedQuiz = quizService.update(id, dto);
        return ResponseEntity.ok(updatedQuiz);
    }

    @Operation(summary = "Obtiene las preguntas de un cuestionario por su ID",
            description = "Incluye la explicación de la respuesta correcta, por lo que es solo para edición. Para resolver el cuestionario usar GET /quiz/{id}/attempt. Requiere rol ADMIN")
    @ApiResponse(responseCode = "200", description = "Preguntas obtenidas correctamente")
    @ApiResponse(responseCode = "401", description = "No autorizado")
    @ApiResponse(responseCode = "404", description = "No existe ningún cuestionario con el ID proporcionado")
    @GetMapping("/{id}/questions")
    public ResponseEntity<List<QuestionDto>> getQuizQuestions(
            @Parameter(description = "ID del cuestionario", required = true)
            @PathVariable long id,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaUnauthorizedException, MathtexpediaNotFoundException {
        logger.debug("Called getQuizQuestions with id: {}", id);

        checkIfAdmin(user);

        List<QuestionDto> questions = questionService.getQuestionsByQuiz(id);
        return ResponseEntity.ok(questions);
    }

    @Operation(summary = "Obtiene las estadísticas de acierto de las preguntas de un cuestionario",
            description = "Por pregunta: respuestas contadas, porcentaje de acierto y cuántas veces se eligió cada opción. Solo cuenta el primer intento de cada usuario en el cuestionario publicado, y el porcentaje (successRate y percentage de las opciones) es null mientras la pregunta tenga menos de 10 respuestas. "
                    + "Ordenadas de la más fallada a la más acertada; las que aún no tienen datos suficientes van al final. Requiere rol ADMIN")
    @ApiResponse(responseCode = "200", description = "Estadísticas obtenidas correctamente")
    @ApiResponse(responseCode = "401", description = "No autorizado")
    @ApiResponse(responseCode = "404", description = "No existe ningún cuestionario con el ID proporcionado")
    @GetMapping("/{id}/questions/stats")
    public ResponseEntity<List<QuestionStatsDto>> getQuizQuestionStats(
            @Parameter(description = "ID del cuestionario", required = true)
            @PathVariable long id,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaUnauthorizedException, MathtexpediaNotFoundException {
        logger.debug("Called getQuizQuestionStats with id: {}", id);

        checkIfAdmin(user);

        return ResponseEntity.ok(questionStatsService.getQuizStats(id));
    }

    @Operation(summary = "Obtiene un cuestionario por su ID para intentar resolverlo",
            description = "Requiere autenticación, pero no requiere rol ADMIN. Si el cuestionario está oculto, solo lo ve un administrador (404 para el resto)")
    @ApiResponse(responseCode = "200", description = "Cuestionario obtenido correctamente")
    @ApiResponse(responseCode = "401", description = "No autorizado")
    @ApiResponse(responseCode = "404", description = "No existe ningún cuestionario con el ID proporcionado")
    @GetMapping("/{id}/attempt")
    public ResponseEntity<QuizForAttemptDto> getQuizForAttempt(
            @Parameter(description = "ID del cuestionario", required = true)
            @PathVariable long id,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaNotFoundException {
        logger.debug("Called getQuizForAttempt with id: {}", id);

        QuizForAttemptDto quizForAttempt = quizService.getQuizForAttempt(id, isAdmin(user));
        return ResponseEntity.ok(quizForAttempt);
    }

    @Operation(summary = "Exporta un cuestionario completo a JSON", description = "Requiere rol ADMIN")
    @ApiResponse(responseCode = "200", description = "Cuestionario exportado correctamente")
    @ApiResponse(responseCode = "401", description = "No autorizado")
    @ApiResponse(responseCode = "404", description = "No existe ningún cuestionario con el ID proporcionado")
    @GetMapping("/{id}/export")
    public ResponseEntity<QuizExportableDto> exportQuiz(
            @Parameter(description = "ID del cuestionario a exportar", required = true)
            @PathVariable long id,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaUnauthorizedException, MathtexpediaNotFoundException {
        logger.debug("Called exportQuiz with id: {}", id);

        checkIfAdmin(user);

        QuizExportableDto exportedQuiz = quizService.exportQuiz(id);
        return ResponseEntity.ok(exportedQuiz);
    }

    @Operation(summary = "Importa un cuestionario completo desde JSON",
            description = "El JSON no incluye asignatura ni tema; se seleccionan aparte al importar. Con publish = true (por defecto) "
                    + "se publica al momento (visible) y se notifica a los usuarios. Con publish = false se queda OCULTO, como al crearlo "
                    + "con POST /quiz/create, sin notificar a nadie; se publica después con PATCH /quiz/{id}/visibility. "
                    + "Se ignoran las position del JSON: las preguntas se numeran 1..n en el orden de la lista, y las opciones de cada pregunta, 1..m. "
                    + "Cada pregunta MULTIPLE_CHOICE debe tener al menos 2 opciones y cada TRUE_FALSE exactamente 2, en ambos casos con exactamente una correcta. "
                    + "Una explanation vacía se guarda como null. Requiere rol ADMIN")
    @ApiResponse(responseCode = "201", description = "Cuestionario importado correctamente")
    @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos (p. ej. una pregunta sin exactamente una opción correcta o una descripción de más de 500 caracteres)")
    @ApiResponse(responseCode = "401", description = "No autorizado")
    @ApiResponse(responseCode = "404", description = "No existe ninguna asignatura o unidad de asignatura con el ID proporcionado")
    @ApiResponse(responseCode = "409", description = "Conflicto al crear el cuestionario")
    @PostMapping("/import")
    public ResponseEntity<QuizDto> importQuiz(
            @Parameter(description = "Cuestionario a importar", required = true)
            @RequestBody @Valid QuizExportableDto dto,
            @Parameter(description = "ID de la asignatura a la que se asocia el cuestionario importado", required = true)
            @RequestParam long subjectId,
            @Parameter(description = "ID del tema al que se asocia el cuestionario importado")
            @RequestParam(required = false) Long subjectUnitId,
            @Parameter(description = "true (por defecto) para publicarlo al momento y notificar a los usuarios; false para dejarlo oculto y publicarlo después con PATCH /quiz/{id}/visibility")
            @RequestParam(defaultValue = "true") boolean publish,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaUnauthorizedException, MathtexpediaInvalidException, MathtexpediaNotFoundException, MathtexpediaConflictException {
        logger.debug("Called importQuiz with dto: {}, subjectId: {}, subjectUnitId: {} and publish: {}", dto, subjectId, subjectUnitId, publish);

        checkIfAdmin(user);

        QuizDto importedQuiz = quizService.importQuiz(dto, subjectId, subjectUnitId, publish);
        return ResponseEntity.status(HttpStatus.CREATED).body(importedQuiz);
    }

    @Operation(summary = "Añade preguntas desde JSON al final de un cuestionario existente",
            description = "Usa el mismo formato de pregunta que el export/import de cuestionarios. Se añaden todas o ninguna. "
                    + "Se ignoran las position del JSON: las preguntas nuevas van a continuación de la última (max(position) + 1 en adelante, "
                    + "o 1..n si el cuestionario está vacío) en el orden de la lista, y las opciones de cada pregunta se numeran 1..m. "
                    + "Se aplica la misma validación que al importar un cuestionario. No cambia la visibilidad del cuestionario ni notifica a nadie. Requiere rol ADMIN")
    @ApiResponse(responseCode = "201", description = "Preguntas creadas, en el orden de la lista")
    @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos (p. ej. una pregunta sin exactamente una opción correcta)")
    @ApiResponse(responseCode = "401", description = "No autorizado")
    @ApiResponse(responseCode = "404", description = "No existe ningún cuestionario con el ID proporcionado")
    @PostMapping("/{id}/questions/import")
    public ResponseEntity<List<QuestionDto>> importQuestions(
            @Parameter(description = "ID del cuestionario al que se añaden las preguntas", required = true)
            @PathVariable long id,
            @Parameter(description = "Preguntas a añadir", required = true)
            @RequestBody @Valid ImportQuestionsDto dto,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaUnauthorizedException, MathtexpediaInvalidException, MathtexpediaNotFoundException, MathtexpediaConflictException {
        logger.debug("Called importQuestions with id: {} and dto: {}", id, dto);

        checkIfAdmin(user);

        List<QuestionDto> createdQuestions = quizService.importQuestions(id, dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdQuestions);
    }

    @Operation(summary = "Envía un intento de cuestionario para su evaluación", description = "Requiere autenticación, pero no requiere rol ADMIN")
    @ApiResponse(responseCode = "200", description = "Intento de cuestionario evaluado correctamente")
    @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos")
    @ApiResponse(responseCode = "401", description = "No autorizado")
    @ApiResponse(responseCode = "404", description = "No existe ningún cuestionario con el ID proporcionado")
    @PostMapping("/{id}/submit")
    public QuizAttemptResultDto submitAttempt(
            @Parameter(description = "ID del cuestionario a enviar", required = true)
            @PathVariable long id,
            @Parameter(description = "Intento de cuestionario a enviar", required = true)
            @RequestBody @Valid SubmitQuizAttemptDto dto,
            @AuthenticationPrincipal UserProfile user
            ) throws MathtexpediaNotFoundException, MathtexpediaUnauthorizedException {
        logger.debug("Called submitAttempt with id: {} and dto: {}", id, dto);

        return quizAttemptService.submitAttempt(id, dto, user);
    }

    @Operation(summary = "Obtiene mis intentos de un cuestionario", description = "Devuelve únicamente los intentos del usuario autenticado en este cuestionario, ordenados del más reciente al más antiguo; nunca los de otros usuarios. Para mostrar solo la mejor puntuación o saber si ya lo ha intentado, usar GET /quiz/{id}/stats. Requiere autenticación, pero no requiere rol ADMIN")
    @ApiResponse(responseCode = "200", description = "Intentos de cuestionario obtenidos correctamente")
    @ApiResponse(responseCode = "401", description = "No autorizado")
    @ApiResponse(responseCode = "404", description = "No existe ningún cuestionario con el ID proporcionado")
    @GetMapping("/{id}/attempts")
    public List<QuizAttemptDto> getAttemptsForQuiz(
            @Parameter(description = "ID del cuestionario", required = true)
            @PathVariable long id,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaUnauthorizedException, MathtexpediaNotFoundException {
        logger.debug("Called getAttemptsForQuiz with id: {}", id);

        return quizAttemptService.getAttemptsForQuiz(id, user);
    }

    @Operation(summary = "Obtiene mis estadísticas de un cuestionario", description = "Estadísticas agregadas de los intentos del usuario autenticado en este cuestionario (totalAttempts, bestScore sobre 10, etc.). Si totalAttempts es 0 el usuario aún no lo ha intentado y el resto de valores son 0. Requiere autenticación, pero no requiere rol ADMIN")
    @ApiResponse(responseCode = "200", description = "Estadísticas de cuestionario obtenidas correctamente")
    @ApiResponse(responseCode = "401", description = "No autorizado")
    @ApiResponse(responseCode = "404", description = "No existe ningún cuestionario con el ID proporcionado")
    @GetMapping("/{id}/stats")
    public ResponseEntity<QuizAttemptStatsDto> getUserStatsForQuiz(
            @Parameter(description = "ID del cuestionario", required = true)
            @PathVariable long id,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaNotFoundException, MathtexpediaUnauthorizedException {
        logger.debug("Called getStatsForQuiz with id: {}", id);

        return ResponseEntity.ok(quizAttemptService.getMyStatsForQuiz(id, user));
    }

    @Operation(summary = "Obtiene la tabla de líderes de un cuestionario por su ID", description = "Solo aparecen los usuarios que han elegido participar (PUT /me/leaderboard); también el propio usuario ha de haberlo hecho para verse. Requiere autenticación, pero no requiere rol ADMIN")
    @ApiResponse(responseCode = "200", description = "Tabla de líderes obtenida correctamente")
    @ApiResponse(responseCode = "401", description = "No autorizado")
    @ApiResponse(responseCode = "404", description = "No existe ningún cuestionario con el ID proporcionado")
    @GetMapping("/{id}/leaderboard")
    public Page<LeaderboardEntryDto> getLeaderboardForQuiz(
            @Parameter(description = "ID del cuestionario", required = true)
            @PathVariable long id,
            @Parameter(description = "Parámetros de paginación")
            Pageable pageable,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaNotFoundException {
        logger.debug("Called getLeaderboardForQuiz with id: {} and pageable: {}", id, pageable);

        return quizAttemptService.getLeaderboardForQuiz(id, pageable, isAdmin(user));
    }
}
