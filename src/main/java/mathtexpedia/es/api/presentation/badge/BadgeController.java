package mathtexpedia.es.api.presentation.badge;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.badge.UserBadgesDto;
import mathtexpedia.es.api.domain.security.UserProfile;
import mathtexpedia.es.api.presentation.GenericController;
import mathtexpedia.es.api.service.badge.BadgeService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Insignias", description = "Insignias, puntos y nivel de los usuarios. Requiere JWT, no requiere rol ADMIN")
@RestController
public class BadgeController extends GenericController {

    private final BadgeService badgeService;

    public BadgeController(BadgeService badgeService) {
        this.badgeService = badgeService;
    }

    @Operation(summary = "Mis insignias, puntos y nivel",
            description = "Devuelve todo el catálogo de insignias con el progreso del usuario autenticado (valor actual de la métrica y si la tiene). " +
                    "Al consultarlo se conceden las que ya cumple, así que es también lo que hay que llamar para que aparezcan las nuevas")
    @ApiResponse(responseCode = "200", description = "Insignias del usuario autenticado")
    @ApiResponse(responseCode = "401", description = "Usuario no autenticado")
    @GetMapping("/me/badges")
    public UserBadgesDto getMyBadges(@AuthenticationPrincipal UserProfile user) throws MathtexpediaUnauthorizedException {
        logger.trace("Called getMyBadges with user: {}", user);

        return badgeService.getMyBadges(user);
    }

    @Operation(summary = "Insignias, puntos y nivel de un usuario",
            description = "Mismo formato que GET /me/badges, para ver el perfil de otro usuario. Al consultarlo también se conceden las que ya cumple")
    @ApiResponse(responseCode = "200", description = "Insignias del usuario")
    @ApiResponse(responseCode = "401", description = "Usuario no autenticado")
    @ApiResponse(responseCode = "404", description = "El usuario no existe o está inactivo")
    @GetMapping("/users/{userId}/badges")
    public UserBadgesDto getBadgesOfUser(
            @Parameter(description = "Identificador interno del usuario", example = "42")
            @PathVariable long userId) throws MathtexpediaNotFoundException {
        logger.trace("Called getBadgesOfUser with userId: {}", userId);

        return badgeService.getBadgesOfUser(userId);
    }
}
