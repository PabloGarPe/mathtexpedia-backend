package mathtexpedia.es.api.service.league;

import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.league.LeagueEntryDto;
import mathtexpedia.es.api.domain.model.league.LeagueStandingDto;
import mathtexpedia.es.api.domain.security.UserProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.YearMonth;

public interface LeagueService {

    /** Liga de la asignatura en un mes (el actual si {@code month} es nulo). */
    Page<LeagueEntryDto> getLeague(long subjectId, YearMonth month, Pageable pageable) throws MathtexpediaNotFoundException, MathtexpediaInvalidException;

    /** Puesto y puntos del usuario autenticado en la liga de la asignatura. */
    LeagueStandingDto getMyStanding(long subjectId, YearMonth month, UserProfile user) throws MathtexpediaNotFoundException, MathtexpediaInvalidException, MathtexpediaUnauthorizedException;

    /** Guarda el podio de cada asignatura en el mes dado, salvo las que ya estaban cerradas. Devuelve cuántas cerró. */
    int closeMonth(YearMonth month);
}
