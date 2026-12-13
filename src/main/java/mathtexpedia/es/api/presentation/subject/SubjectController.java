package mathtexpedia.es.api.presentation.subject;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mathtexpedia.es.api.domain.exception.MathtexpediaConflictException;
import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.quiz.QuizDto;
import mathtexpedia.es.api.domain.model.subject.CreateSubjectDto;
import mathtexpedia.es.api.domain.model.subject.SubjectDetailDto;
import mathtexpedia.es.api.domain.model.subject.UpdateSubjectDto;
import mathtexpedia.es.api.domain.model.subjectUnit.CreateSubjectUnitDto;
import mathtexpedia.es.api.domain.model.error.FieldErrorDto;
import mathtexpedia.es.api.domain.model.subjectUnit.SetSubjectUnitToolsDto;
import mathtexpedia.es.api.domain.model.subjectUnit.SubjectUnitDetailDto;
import mathtexpedia.es.api.domain.model.subjectUnit.UpdateSubjectUnitDto;
import mathtexpedia.es.api.domain.security.UserProfile;
import mathtexpedia.es.api.presentation.GenericController;
import mathtexpedia.es.api.service.quiz.QuizService;
import mathtexpedia.es.api.service.subject.SubjectService;
import mathtexpedia.es.api.service.subjectUnit.SubjectUnitService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Subjects", description = "Gestión de asignaturas y temas (crear/borrar/actualizar requiere rol ADMIN; consultar cuestionarios requiere autenticación)")
@RestController
@RequestMapping("/subject")
public class SubjectController extends GenericController {

    private final SubjectService subjectService;
    private final SubjectUnitService subjectUnitService;
    private final QuizService quizService;

    public SubjectController(SubjectService subjectService, SubjectUnitService subjectUnitService, QuizService quizService) {
        this.subjectService = subjectService;
        this.subjectUnitService = subjectUnitService;
        this.quizService = quizService;
    }

    @Operation(summary = "Crea una nueva asignatura en el catálogo",
            description = "Requiere rol ADMIN. Opcionalmente la coloca en grados con 'placements' (sin colocaciones si es nulo o vacío)")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Asignatura creada"),
            @ApiResponse(responseCode = "400", description = "Colocación inválida: grado repetido en la lista o año fuera de los años del grado"),
            @ApiResponse(responseCode = "404", description = "Alguna colocación referencia un grado que no existe"),
            @ApiResponse(responseCode = "409", description = "Ya existe una asignatura con ese nombre"),
            @ApiResponse(responseCode = "401", description = "El usuario autenticado no tiene rol ADMIN")
    })
    @PostMapping("/create")
    public ResponseEntity<SubjectDetailDto> createSubject(
            @Parameter(description = "Datos de la asignatura a crear", required = true)
            @RequestBody @Valid CreateSubjectDto dto,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaConflictException, MathtexpediaUnauthorizedException,
            MathtexpediaNotFoundException, MathtexpediaInvalidException {
        logger.debug("Called createSubject with dto {}", dto);

        checkIfAdmin(user);

        SubjectDetailDto createdSubject = subjectService.create(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdSubject);
    }

    @Operation(summary = "Elimina una asignatura del catálogo", description = "Requiere rol ADMIN")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Asignatura eliminada"),
            @ApiResponse(responseCode = "404", description = "No existe ninguna asignatura con ese ID"),
            @ApiResponse(responseCode = "409", description = "No se puede eliminar la asignatura porque tiene temas asociados"),
            @ApiResponse(responseCode = "401", description = "El usuario autenticado no tiene rol ADMIN")
    })
    @DeleteMapping("/delete/{id}")
    public ResponseEntity<Void> deleteSubject(
            @Parameter(description = "ID de la asignatura a eliminar", required = true)
            @PathVariable long id,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaUnauthorizedException, MathtexpediaConflictException, MathtexpediaNotFoundException {
        logger.debug("Called deleteSubject with id {}", id);

        checkIfAdmin(user);

        subjectService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Actualiza una asignatura del catálogo",
            description = "Requiere rol ADMIN. Si 'placements' es nulo no se tocan las colocaciones; si es una lista (también vacía) "
                    + "reemplaza el conjunto completo de colocaciones")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Asignatura actualizada"),
            @ApiResponse(responseCode = "400", description = "Colocación inválida: grado repetido en la lista o año fuera de los años del grado"),
            @ApiResponse(responseCode = "404", description = "No existe ninguna asignatura con ese ID o alguna colocación referencia un grado que no existe"),
            @ApiResponse(responseCode = "401", description = "El usuario autenticado no tiene rol ADMIN"),
            @ApiResponse(responseCode = "409", description = "Ya existe una asignatura con ese nombre")
    })
    @PutMapping("/update/{id}")
    public ResponseEntity<SubjectDetailDto> updateSubject(
            @Parameter(description = "ID de la asignatura a actualizar", required = true)
            @PathVariable long id,
            @Parameter(description = "Datos para actualizar la asignatura", required = true)
            @RequestBody @Valid UpdateSubjectDto dto,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaUnauthorizedException, MathtexpediaNotFoundException, MathtexpediaConflictException,
            MathtexpediaInvalidException {
        logger.debug("Called updateSubject with id {} and dto {}", id, dto);

        checkIfAdmin(user);

        SubjectDetailDto updatedSubject = subjectService.update(id, dto);
        return ResponseEntity.ok(updatedSubject);
    }

    @Operation(summary = "Obtiene todos los cuestionarios de una asignatura",
            description = "Requiere autenticación, pero no requiere rol ADMIN. Los cuestionarios ocultos solo se incluyen para administradores")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de cuestionarios obtenida"),
            @ApiResponse(responseCode = "401", description = "No autorizado"),
            @ApiResponse(responseCode = "404", description = "No existe ninguna asignatura con ese ID")
    })
    @GetMapping("/{id}/quizzes")
    public ResponseEntity<List<QuizDto>> getSubjectQuizzes(
            @Parameter(description = "ID de la asignatura", required = true)
            @PathVariable long id,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaNotFoundException {
        logger.debug("Called getSubjectQuizzes with id {}", id);

        List<QuizDto> quizzes = quizService.getQuizzesBySubject(id, isAdmin(user));
        return ResponseEntity.ok(quizzes);
    }

    @Operation(summary = "Obtiene todos los cuestionarios de un tema",
            description = "Requiere autenticación, pero no requiere rol ADMIN. Los cuestionarios ocultos solo se incluyen para administradores")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de cuestionarios obtenida"),
            @ApiResponse(responseCode = "401", description = "No autorizado"),
            @ApiResponse(responseCode = "404", description = "No existe ningún tema con ese ID")
    })
    @GetMapping("/unit/{id}/quizzes")
    public ResponseEntity<List<QuizDto>> getSubjectUnitQuizzes(
            @Parameter(description = "ID del tema", required = true)
            @PathVariable long id,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaNotFoundException {
        logger.debug("Called getSubjectUnitQuizzes with id {}", id);

        List<QuizDto> quizzes = quizService.getQuizzesBySubjectUnit(id, isAdmin(user));
        return ResponseEntity.ok(quizzes);
    }

    @Operation(summary = "Crea un nuevo tema para una asignatura", description = "Requiere rol ADMIN")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Tema creado"),
            @ApiResponse(responseCode = "404", description = "No existe ninguna asignatura con ese ID"),
            @ApiResponse(responseCode = "409", description = "Ya existe un tema con ese nombre para la asignatura"),
            @ApiResponse(responseCode = "401", description = "El usuario autenticado no tiene rol ADMIN")
    })
    @PostMapping("/{subjectId}/unit/create")
    public ResponseEntity<SubjectUnitDetailDto> createSubjectUnit(
            @Parameter(description = "ID de la asignatura a la que pertenece el tema", required = true)
            @PathVariable long subjectId,
            @Parameter(description = "Datos del tema a crear", required = true)
            @RequestBody @Valid CreateSubjectUnitDto dto,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaUnauthorizedException, MathtexpediaNotFoundException, MathtexpediaConflictException {
        logger.debug("Called createSubjectUnit with subjectId {} and dto {}", subjectId, dto);

        checkIfAdmin(user);

        SubjectUnitDetailDto createdSubjectUnit = subjectUnitService.create(dto, subjectId);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdSubjectUnit);
    }

    @Operation(summary = "Elimina un tema de una asignatura", description = "Requiere rol ADMIN")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Tema eliminado"),
            @ApiResponse(responseCode = "404", description = "No existe ningún tema con ese ID"),
            @ApiResponse(responseCode = "401", description = "El usuario autenticado no tiene rol ADMIN"),
            @ApiResponse(responseCode = "409", description = "No se puede eliminar el tema porque tiene PDFs asociados")
    })
    @DeleteMapping("/unit/delete/{id}")
    public ResponseEntity<Void> deleteSubjectUnit(
            @Parameter(description = "ID del tema a eliminar", required = true)
            @PathVariable long id,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaUnauthorizedException, MathtexpediaNotFoundException, MathtexpediaConflictException {
        logger.debug("Called deleteSubjectUnit with id {}", id);

        checkIfAdmin(user);

        subjectUnitService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Actualiza un tema de una asignatura", description = "Requiere rol ADMIN")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tema actualizado"),
            @ApiResponse(responseCode = "404", description = "No existe ningún tema con ese ID"),
            @ApiResponse(responseCode = "401", description = "El usuario autenticado no tiene rol ADMIN"),
            @ApiResponse(responseCode = "409", description = "Ya existe un tema con ese nombre para la asignatura")
    })
    @PutMapping("/unit/update/{id}")
    public ResponseEntity<SubjectUnitDetailDto> updateSubjectUnit(
            @Parameter(description = "ID del tema a actualizar", required = true)
            @PathVariable long id,
            @Parameter(description = "Datos para actualizar el tema", required = true)
            @RequestBody @Valid UpdateSubjectUnitDto dto,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaUnauthorizedException, MathtexpediaNotFoundException, MathtexpediaConflictException,
            MathtexpediaInvalidException {
        logger.debug("Called updateSubjectUnit with id {} and dto {}", id, dto);

        checkIfAdmin(user);

        SubjectUnitDetailDto updatedSubjectUnit = subjectUnitService.update(id, dto);
        return ResponseEntity.ok(updatedSubjectUnit);
    }

    @Operation(summary = "Vincula herramientas del frontend a un tema",
            description = "Requiere rol ADMIN. Reemplaza la lista de herramientas del tema (como placements en la asignatura): una lista vacía quita todas y el orden del array es el orden de las herramientas. " +
                    "El backend no conoce las herramientas, solo guarda sus slugs: no se validan contra ninguna lista, el frontend descarta los que no conozca. " +
                    "El 400 lleva un cuerpo { field, message } que dice qué campo falla")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Herramientas del tema actualizadas"),
            @ApiResponse(responseCode = "400", description = "Slug no válido (1 a 80 caracteres: minúsculas, dígitos y guiones, sin repetidos) o más de 30 herramientas",
                    content = @Content(schema = @Schema(implementation = FieldErrorDto.class))),
            @ApiResponse(responseCode = "401", description = "El usuario autenticado no tiene rol ADMIN"),
            @ApiResponse(responseCode = "404", description = "No existe ningún tema con ese ID")
    })
    @PutMapping("/unit/{id}/tools")
    public ResponseEntity<SubjectUnitDetailDto> setSubjectUnitTools(
            @Parameter(description = "ID del tema", required = true)
            @PathVariable long id,
            @Parameter(description = "Slugs de las herramientas del tema, en su orden", required = true)
            @RequestBody SetSubjectUnitToolsDto dto,
            @AuthenticationPrincipal UserProfile user
    ) throws MathtexpediaUnauthorizedException, MathtexpediaNotFoundException, MathtexpediaInvalidException {
        logger.debug("Called setSubjectUnitTools with id {} and dto {}", id, dto);

        checkIfAdmin(user);

        return ResponseEntity.ok(subjectUnitService.setTools(id, dto));
    }
}
