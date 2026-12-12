package mathtexpedia.es.api.presentation.league;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.league.LeagueEntryDto;
import mathtexpedia.es.api.domain.model.league.LeagueStandingDto;
import mathtexpedia.es.api.domain.security.UserProfile;
import mathtexpedia.es.api.presentation.GenericController;
import mathtexpedia.es.api.service.league.LeagueService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;

@Tag(name = "Ligas", description = "Ligas mensuales por asignatura. Requiere JWT, no requiere rol ADMIN")
@RestController
@RequestMapping("/subject/{subjectId}/league")
public class LeagueController extends GenericController {

    private final LeagueService leagueService;

    public LeagueController(LeagueService leagueService) {
        this.leagueService = leagueService;
    }

    @Operation(summary = "Liga mensual de una asignatura",
            description = "Clasificación de los usuarios que han elegido participar (PUT /me/leaderboard). Cada usuario puntúa, por cuestionario de la asignatura, " +
                    "su mejor puntuación ponderada (adjustedScore) del mes y se suman; repetir el mismo cuestionario no suma. La liga se reinicia el día 1 de cada mes (hora de Madrid). " +
                    "Sin month, el mes en curso; los meses anteriores se pueden consultar. Los tres primeros de cada mes cerrado reciben insignias")
    @ApiResponse(responseCode = "200", description = "Clasificación del mes, de más a menos puntos")
    @ApiResponse(responseCode = "400", description = "Mes con formato inválido o futuro")
    @ApiResponse(responseCode = "401", description = "Usuario no autenticado")
    @ApiResponse(responseCode = "404", description = "No existe ninguna asignatura con ese ID")
    @GetMapping
    public Page<LeagueEntryDto> getLeague(
            @Parameter(description = "ID de la asignatura", required = true)
            @PathVariable long subjectId,
            @Parameter(description = "Mes de la liga (yyyy-MM). Por defecto, el mes en curso", example = "2026-11")
            @RequestParam(required = false) @DateTimeFormat(pattern = "uuuu-MM") YearMonth month,
            @Parameter(description = "Parámetros de paginación")
            Pageable pageable) throws MathtexpediaNotFoundException, MathtexpediaInvalidException {
        logger.debug("Called getLeague with subjectId: {}, month: {} and pageable: {}", subjectId, month, pageable);

        return leagueService.getLeague(subjectId, month, pageable);
    }

    @Operation(summary = "Mi puesto en la liga de una asignatura",
            description = "Puesto y puntos del usuario autenticado y cuándo se reinicia la liga. Si no ha elegido participar, participating es false y el resto va a nulo; " +
                    "si participa pero aún no tiene intentos ese mes, rank va a nulo y score es 0")
    @ApiResponse(responseCode = "200", description = "Estado del usuario en la liga")
    @ApiResponse(responseCode = "400", description = "Mes con formato inválido o futuro")
    @ApiResponse(responseCode = "401", description = "Usuario no autenticado")
    @ApiResponse(responseCode = "404", description = "No existe ninguna asignatura con ese ID")
    @GetMapping("/me")
    public LeagueStandingDto getMyStanding(
            @Parameter(description = "ID de la asignatura", required = true)
            @PathVariable long subjectId,
            @Parameter(description = "Mes de la liga (yyyy-MM). Por defecto, el mes en curso", example = "2026-11")
            @RequestParam(required = false) @DateTimeFormat(pattern = "uuuu-MM") YearMonth month,
            @AuthenticationPrincipal UserProfile user) throws MathtexpediaNotFoundException, MathtexpediaInvalidException, MathtexpediaUnauthorizedException {
        logger.debug("Called getMyStanding with subjectId: {}, month: {} and user: {}", subjectId, month, user);

        return leagueService.getMyStanding(subjectId, month, user);
    }
}
