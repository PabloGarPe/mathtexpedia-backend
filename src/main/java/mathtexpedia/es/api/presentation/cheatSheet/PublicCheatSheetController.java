package mathtexpedia.es.api.presentation.cheatSheet;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaPlanRequiredException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.cheatSheet.CheatSheetDto;
import mathtexpedia.es.api.domain.security.UserProfile;
import mathtexpedia.es.api.infrastructure.application.PublicEndpoint;
import mathtexpedia.es.api.presentation.GenericController;
import mathtexpedia.es.api.service.cheatSheet.CheatSheetService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;

@Tag(name = "Chuletas públicas", description = "Consulta de chuletas (resúmenes de una página) sin necesidad de autenticación")
@RestController
@RequestMapping("cheatsheet")
public class PublicCheatSheetController extends GenericController implements PublicEndpoint {

    private final CheatSheetService cheatSheetService;

    public PublicCheatSheetController(CheatSheetService cheatSheetService) {
        this.cheatSheetService = cheatSheetService;
    }

    @Operation(summary = "Lista las chuletas visibles",
            description = "Solo metadatos y número de secciones, sin el contenido, por orden alfabético de título. "
                    + "Los dos filtros son opcionales y se combinan; sin ninguno, devuelve todas. Las ocultas nunca aparecen",
            security = { @SecurityRequirement })
    @ApiResponse(responseCode = "200", description = "Lista de chuletas (vacía si ninguna cumple)")
    @GetMapping
    public List<CheatSheetDto> getCheatSheets(
            @Parameter(description = "Solo las de esa asignatura (incluye las de sus temas)")
            @RequestParam(required = false) Long subjectId,
            @Parameter(description = "Solo las de ese tema")
            @RequestParam(required = false) Long subjectUnitId) {
        return cheatSheetService.getPublicList(subjectId, subjectUnitId);
    }

    @Operation(summary = "Ficha pública de una chuleta",
            description = "Metadatos, nivel de acceso e índice ('index': títulos de las secciones). Sin el contenido",
            security = { @SecurityRequirement })
    @ApiResponse(responseCode = "200", description = "Ficha de la chuleta")
    @ApiResponse(responseCode = "404", description = "No existe ninguna chuleta visible con ese id")
    @GetMapping("{id}")
    public ResponseEntity<CheatSheetDto> getCheatSheet(
            @Parameter(description = "Id de la chuleta", required = true) @PathVariable long id) throws MathtexpediaNotFoundException {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic())
                .body(cheatSheetService.getPublicSheet(id));
    }

    @Operation(summary = "Chuleta completa con JWT opcional",
            description = "Igual que GET /cheatsheet/{id}, pero accesible sin sesión cuando la chuleta es PUBLIC. "
                    + "El JWT es opcional y se exige según el 'accessLevel': PUBLIC no lo requiere, REGISTERED sí, y PREMIUM "
                    + "requiere además un plan (todavía no existen: solo pasan administradores). No se cachea. Con sesión, registra la apertura "
                    + "(evento CHEATSHEET_VIEWED), como GET /cheatsheet/{id}",
            security = { @SecurityRequirement })
    @ApiResponse(responseCode = "200", description = "Chuleta con todas sus secciones")
    @ApiResponse(responseCode = "401", description = "La chuleta no es PUBLIC y no hay token, o el token no es válido")
    @ApiResponse(responseCode = "403", description = "La chuleta es PREMIUM y el usuario no tiene plan (cuerpo con 'code': PLAN_REQUIRED)")
    @ApiResponse(responseCode = "404", description = "No existe ninguna chuleta visible con ese id")
    @GetMapping("{id}/content")
    public ResponseEntity<CheatSheetDto> getContent(
            @Parameter(description = "Id de la chuleta", required = true) @PathVariable long id,
            @AuthenticationPrincipal UserProfile user)
            throws MathtexpediaNotFoundException, MathtexpediaUnauthorizedException, MathtexpediaPlanRequiredException {
        logger.debug("Called getContent of cheat sheet {} by user {}", id, user == null ? "anonymous" : user.getId());

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(cheatSheetService.getFullSheet(id, user));
    }
}
