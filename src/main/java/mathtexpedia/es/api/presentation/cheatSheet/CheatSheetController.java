package mathtexpedia.es.api.presentation.cheatSheet;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaPlanRequiredException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.cheatSheet.CheatSheetDto;
import mathtexpedia.es.api.domain.model.cheatSheet.ImportCheatSheetDto;
import mathtexpedia.es.api.domain.model.cheatSheet.UpdateCheatSheetDto;
import mathtexpedia.es.api.domain.model.cheatSheet.UpdateCheatSheetVisibilityDto;
import mathtexpedia.es.api.domain.model.error.FieldErrorDto;
import mathtexpedia.es.api.domain.security.UserProfile;
import mathtexpedia.es.api.presentation.GenericController;
import mathtexpedia.es.api.service.cheatSheet.CheatSheetService;
import org.slf4j.event.Level;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import tools.jackson.core.JacksonException;

import java.util.List;

@Tag(name = "Chuletas", description = "Resúmenes de una página por asignatura o tema, en Markdown + LaTeX. Lectura con sesión; crear, editar y borrar requiere rol ADMIN")
@RestController
@RequestMapping("/cheatsheet")
public class CheatSheetController extends GenericController {

    private final CheatSheetService cheatSheetService;

    public CheatSheetController(CheatSheetService cheatSheetService) {
        this.cheatSheetService = cheatSheetService;
    }

    @Operation(summary = "Lista todas las chuletas, también las ocultas",
            description = "Solo metadatos y número de secciones. Es lo que necesita el panel de administración. Requiere rol ADMIN")
    @ApiResponse(responseCode = "200", description = "Lista de chuletas")
    @ApiResponse(responseCode = "401", description = "No autorizado")
    @GetMapping
    public List<CheatSheetDto> getAll(
            @Parameter(description = "Solo las de esa asignatura") @RequestParam(required = false) Long subjectId,
            @Parameter(description = "Solo las de ese tema") @RequestParam(required = false) Long subjectUnitId,
            @AuthenticationPrincipal UserProfile user) throws MathtexpediaUnauthorizedException {
        checkIfAdmin(user);

        return cheatSheetService.getAllForAdmin(subjectId, subjectUnitId);
    }

    @Operation(summary = "Lee una chuleta completa",
            description = "Con todas las secciones y bloques. Exige sesión; según su 'accessLevel' (REGISTERED, o PREMIUM, que todavía solo pasa "
                    + "a administradores). Las chuletas PUBLIC también se pueden leer sin sesión en GET /public/cheatsheet/{id}/content. "
                    + "Para un usuario que no es administrador, una chuleta oculta no existe (404). Con sesión, registra la apertura "
                    + "(evento CHEATSHEET_VIEWED): es lo que da por hecho un paso CHEATSHEET de la ruta de estudio")
    @ApiResponse(responseCode = "200", description = "Chuleta con todas sus secciones")
    @ApiResponse(responseCode = "401", description = "No autenticado")
    @ApiResponse(responseCode = "403", description = "La chuleta es PREMIUM y el usuario no tiene plan (cuerpo con 'code': PLAN_REQUIRED)")
    @ApiResponse(responseCode = "404", description = "No existe ninguna chuleta con ese id (o está oculta y no eres administrador)")
    @GetMapping("/{id}")
    public ResponseEntity<CheatSheetDto> getCheatSheet(
            @Parameter(description = "Id de la chuleta", required = true) @PathVariable long id,
            @AuthenticationPrincipal UserProfile user)
            throws MathtexpediaNotFoundException, MathtexpediaUnauthorizedException, MathtexpediaPlanRequiredException {
        logger.debug("Called getCheatSheet with id: {}", id);

        return ResponseEntity.ok(cheatSheetService.getFullSheet(id, user));
    }

    @Operation(summary = "Importa una chuleta desde JSON",
            description = "Nace OCULTA salvo con \"publish\": true. 'accessLevel' es opcional (por defecto REGISTERED). Límites: 20 secciones, "
                    + "30 bloques por sección, 2.000 caracteres por bloque, títulos de hasta 120 y descripción de hasta 500. "
                    + "Los 'type' válidos son definition, theorem, formula, procedure, example y note. Los textos se recortan y un título "
                    + "de bloque vacío se guarda como null. Cualquier error de validación devuelve 400 con cuerpo { field, message } que "
                    + "dice qué campo falla, p. ej. {\"field\": \"sections[2].blocks[0].content\", \"message\": \"must have at most 2000 characters\"}. "
                    + "Requiere rol ADMIN")
    @ApiResponse(responseCode = "201", description = "Chuleta creada, con todas sus secciones")
    @ApiResponse(responseCode = "400", description = "Datos inválidos; el cuerpo dice qué campo")
    @ApiResponse(responseCode = "401", description = "No autorizado")
    @ApiResponse(responseCode = "404", description = "No existe la asignatura o el tema indicados")
    @PostMapping("/import")
    public ResponseEntity<CheatSheetDto> importCheatSheet(
            @Parameter(description = "Chuleta a importar", required = true) @RequestBody ImportCheatSheetDto dto,
            @AuthenticationPrincipal UserProfile user)
            throws MathtexpediaUnauthorizedException, MathtexpediaInvalidException, MathtexpediaNotFoundException {
        logger.debug("Called importCheatSheet with title: {}", dto.getTitle());

        checkIfAdmin(user);

        return ResponseEntity.status(HttpStatus.CREATED).body(cheatSheetService.importSheet(dto));
    }

    @Operation(summary = "Reemplaza una chuleta",
            description = "Sustituye título, descripción, asignatura/tema y secciones por los enviados. No cambia la visibilidad "
                    + "(para eso, PATCH /cheatsheet/{id}/visibility) y 'accessLevel' nulo conserva el actual. Misma validación y mismos "
                    + "400 con cuerpo { field, message } que al importar. Requiere rol ADMIN")
    @ApiResponse(responseCode = "200", description = "Chuleta actualizada, con todas sus secciones")
    @ApiResponse(responseCode = "400", description = "Datos inválidos; el cuerpo dice qué campo")
    @ApiResponse(responseCode = "401", description = "No autorizado")
    @ApiResponse(responseCode = "404", description = "No existe la chuleta, la asignatura o el tema")
    @PutMapping("/{id}")
    public ResponseEntity<CheatSheetDto> updateCheatSheet(
            @Parameter(description = "Id de la chuleta", required = true) @PathVariable long id,
            @RequestBody UpdateCheatSheetDto dto,
            @AuthenticationPrincipal UserProfile user)
            throws MathtexpediaUnauthorizedException, MathtexpediaInvalidException, MathtexpediaNotFoundException {
        logger.debug("Called updateCheatSheet with id: {}", id);

        checkIfAdmin(user);

        return ResponseEntity.ok(cheatSheetService.update(id, dto));
    }

    @Operation(summary = "Publica u oculta una chuleta",
            description = "Las ocultas solo las ve un administrador. Solo la primera publicación fija 'publishedAt'. Requiere rol ADMIN")
    @ApiResponse(responseCode = "200", description = "Visibilidad actualizada (también si ya estaba en ese estado)")
    @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos")
    @ApiResponse(responseCode = "401", description = "No autorizado")
    @ApiResponse(responseCode = "404", description = "No existe ninguna chuleta con ese id")
    @PatchMapping("/{id}/visibility")
    public ResponseEntity<CheatSheetDto> updateVisibility(
            @Parameter(description = "Id de la chuleta", required = true) @PathVariable long id,
            @RequestBody @Valid UpdateCheatSheetVisibilityDto dto,
            @AuthenticationPrincipal UserProfile user)
            throws MathtexpediaUnauthorizedException, MathtexpediaInvalidException, MathtexpediaNotFoundException {
        logger.debug("Called updateVisibility with id: {} and dto: {}", id, dto);

        checkIfAdmin(user);

        return ResponseEntity.ok(cheatSheetService.setVisibility(id, dto.getVisible()));
    }

    @Operation(summary = "Elimina una chuleta", description = "Requiere rol ADMIN")
    @ApiResponse(responseCode = "204", description = "Chuleta eliminada")
    @ApiResponse(responseCode = "401", description = "No autorizado")
    @ApiResponse(responseCode = "404", description = "No existe ninguna chuleta con ese id")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCheatSheet(
            @Parameter(description = "Id de la chuleta", required = true) @PathVariable long id,
            @AuthenticationPrincipal UserProfile user) throws MathtexpediaUnauthorizedException, MathtexpediaNotFoundException {
        logger.debug("Called deleteCheatSheet with id: {}", id);

        checkIfAdmin(user);

        cheatSheetService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Un JSON con un tipo que no encaja (p. ej. {@code "sections": 3}) o ilegible: el 400 también dice qué campo falla,
     * con la misma forma que los errores de validación del servicio. Solo afecta a las chuletas.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadableException(HttpMessageNotReadableException e) {
        logErrorAndHttpResponse(e, "400", Level.WARN);

        String field = "body";
        String message = "is not a valid JSON for this request";

        if (e.getCause() instanceof JacksonException jackson && !jackson.getPath().isEmpty()) {
            StringBuilder path = new StringBuilder();
            for (JacksonException.Reference reference : jackson.getPath()) {
                if (reference.getPropertyName() != null)
                    path.append(path.isEmpty() ? "" : ".").append(reference.getPropertyName());
                else if (reference.getIndex() >= 0)
                    path.append('[').append(reference.getIndex()).append(']');
            }
            field = path.toString();
            message = "has an invalid value or type";
        }

        return ResponseEntity.badRequest().body(new FieldErrorDto(field, message));
    }
}
