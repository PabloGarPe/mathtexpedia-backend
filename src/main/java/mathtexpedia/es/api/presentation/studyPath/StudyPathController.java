package mathtexpedia.es.api.presentation.studyPath;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import mathtexpedia.es.api.domain.exception.MathtexpediaFieldInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.studyPath.*;
import mathtexpedia.es.api.domain.security.UserProfile;
import mathtexpedia.es.api.presentation.GenericController;
import mathtexpedia.es.api.service.studyPath.StudyPathService;
import org.slf4j.event.Level;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Rutas de estudio", description = "Edición de las rutas (rol ADMIN) y progreso del usuario autenticado")
@RestController
public class StudyPathController extends GenericController {

    private final StudyPathService studyPathService;

    public StudyPathController(StudyPathService studyPathService) {
        this.studyPathService = studyPathService;
    }

    @Operation(summary = "Ruta de estudio de una asignatura, con los cuestionarios y chuletas ocultos", description = "Requiere rol ADMIN")
    @ApiResponse(responseCode = "200", description = "Ruta obtenida (puede estar vacía)")
    @ApiResponse(responseCode = "401", description = "El usuario autenticado no tiene rol ADMIN")
    @ApiResponse(responseCode = "404", description = "No existe ninguna asignatura con ese ID")
    @GetMapping("/subject/{subjectId}/study-path")
    public StudyPathDto getStudyPath(
            @Parameter(description = "ID de la asignatura", required = true)
            @PathVariable long subjectId,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaNotFoundException, MathtexpediaUnauthorizedException {
        checkIfAdmin(user);

        return studyPathService.getStudyPath(subjectId, true);
    }

    @Operation(summary = "Reemplaza la ruta de un tema", description = "Requiere rol ADMIN. El orden es el de la lista; vacía, quita la ruta. Pasos admitidos: PDF, QUIZ, TOOL y CHEATSHEET "
                    + "(la chuleta debe ser de la asignatura y, si es de un tema, de este mismo). SIMULATION solo se admite en el cierre")
    @ApiResponse(responseCode = "200", description = "Ruta guardada")
    @ApiResponse(responseCode = "400", description = "Paso inválido",
            content = @Content(schema = @Schema(implementation = FieldErrorDto.class)))
    @ApiResponse(responseCode = "401", description = "El usuario autenticado no tiene rol ADMIN")
    @ApiResponse(responseCode = "404", description = "No existe ningún tema con ese ID")
    @PutMapping("/subject/unit/{unitId}/study-path")
    public StudyPathStepsDto replaceUnitPath(
            @Parameter(description = "ID del tema", required = true)
            @PathVariable long unitId,
            @RequestBody SaveStudyPathDto dto,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaNotFoundException, MathtexpediaInvalidException, MathtexpediaUnauthorizedException {
        checkIfAdmin(user);

        return studyPathService.replaceUnitPath(unitId, dto);
    }

    @Operation(summary = "Reemplaza el cierre de la ruta de una asignatura",
            description = "Requiere rol ADMIN. Admite PDF, QUIZ, TOOL, CHEATSHEET (solo chuletas sin tema) y SIMULATION "
                    + "(questionCount de 10 a 50, timeLimitMinutes opcional y minScore, 5 por defecto). Un simulacro está hecho si el usuario "
                    + "tiene alguno entregado de la asignatura, dentro de tiempo y con nota >= minScore, sea cual sea su número de preguntas")
    @ApiResponse(responseCode = "200", description = "Cierre guardado")
    @ApiResponse(responseCode = "400", description = "Paso inválido",
            content = @Content(schema = @Schema(implementation = FieldErrorDto.class)))
    @ApiResponse(responseCode = "401", description = "El usuario autenticado no tiene rol ADMIN")
    @ApiResponse(responseCode = "404", description = "No existe ninguna asignatura con ese ID")
    @PutMapping("/subject/{subjectId}/study-path/closing")
    public StudyPathStepsDto replaceClosingPath(
            @Parameter(description = "ID de la asignatura", required = true)
            @PathVariable long subjectId,
            @RequestBody SaveStudyPathDto dto,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaNotFoundException, MathtexpediaInvalidException, MathtexpediaUnauthorizedException {
        checkIfAdmin(user);

        return studyPathService.replaceClosingPath(subjectId, dto);
    }

    @Operation(summary = "Mi progreso en la ruta de una asignatura")
    @ApiResponse(responseCode = "200", description = "Progreso del usuario autenticado")
    @ApiResponse(responseCode = "401", description = "Usuario no autenticado")
    @ApiResponse(responseCode = "404", description = "No existe ninguna asignatura con ese ID")
    @GetMapping("/me/subject/{subjectId}/study-path/progress")
    public StudyPathProgressDto getProgress(
            @Parameter(description = "ID de la asignatura", required = true)
            @PathVariable long subjectId,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaNotFoundException, MathtexpediaUnauthorizedException {
        return studyPathService.getProgress(subjectId, user);
    }

    @Operation(summary = "Mi progreso resumido en varias asignaturas",
            description = "Una entrada por cada asignatura pedida que tenga ruta")
    @ApiResponse(responseCode = "200", description = "Resúmenes")
    @ApiResponse(responseCode = "400", description = "Demasiadas asignaturas",
            content = @Content(schema = @Schema(implementation = FieldErrorDto.class)))
    @ApiResponse(responseCode = "401", description = "Usuario no autenticado")
    @GetMapping("/me/study-paths")
    public List<StudyPathSummaryDto> getSummaries(
            @Parameter(description = "IDs de las asignaturas, separados por comas", required = true)
            @RequestParam List<Long> subjectIds,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaInvalidException, MathtexpediaUnauthorizedException {
        return studyPathService.getSummaries(subjectIds, user);
    }

    @Override
    protected ResponseEntity<Object> handleMathtexpediaInvalidException(MathtexpediaInvalidException e) {
        logErrorAndHttpResponse(e, "400", Level.WARN);

        String field = e instanceof MathtexpediaFieldInvalidException invalid ? invalid.getField() : "body";
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new FieldErrorDto(field, e.getMessage()));
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadableException(HttpMessageNotReadableException e) {
        logErrorAndHttpResponse(e, "400", Level.WARN);

        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new FieldErrorDto("body", "El cuerpo no es un JSON válido o algún campo tiene un tipo incorrecto"));
    }
}
