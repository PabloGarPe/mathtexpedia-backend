package mathtexpedia.es.api.service.league;

import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.league.LeagueEntryDto;
import mathtexpedia.es.api.domain.model.league.LeagueStandingDto;
import mathtexpedia.es.api.domain.security.UserProfile;
import mathtexpedia.es.api.persistence.league.LeagueBestScoreRow;
import mathtexpedia.es.api.persistence.league.LeagueDataService;
import mathtexpedia.es.api.persistence.subject.SubjectDataService;
import mathtexpedia.es.api.persistence.user.UserAccount;
import mathtexpedia.es.api.service.userAccount.UserAccountService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Liga mensual por asignatura. Puntúa, por cada cuestionario de la asignatura, la mejor puntuación ponderada del mes
 * (no la suma de intentos: repetir el mismo test no sube) y suma las de todos los cuestionarios. El mes va en hora de Madrid.
 * Solo aparecen los usuarios que han elegido participar.
 */
@Service
public class LeagueServiceImpl implements LeagueService {

    public static final ZoneId ZONE = ZoneId.of("Europe/Madrid");

    /** Puestos que se guardan al cerrar el mes y dan insignia. */
    static final int PODIUM_SIZE = 3;

    private final Logger logger = LoggerFactory.getLogger(LeagueServiceImpl.class);
    private final LeagueDataService leagueDataService;
    private final SubjectDataService subjectDataService;
    private final UserAccountService userAccountService;

    public LeagueServiceImpl(LeagueDataService leagueDataService, SubjectDataService subjectDataService, UserAccountService userAccountService) {
        this.leagueDataService = leagueDataService;
        this.subjectDataService = subjectDataService;
        this.userAccountService = userAccountService;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LeagueEntryDto> getLeague(long subjectId, YearMonth month, Pageable pageable) throws MathtexpediaNotFoundException, MathtexpediaInvalidException {
        YearMonth period = resolveMonth(month);
        logger.info("Fetching league of subjectId: {} for {}", subjectId, period);

        checkSubjectExists(subjectId);

        List<LeagueEntryDto> ranking = ranking(subjectId, period);
        int from = (int) Math.min(pageable.getOffset(), ranking.size());
        int to = Math.min(from + pageable.getPageSize(), ranking.size());
        return new PageImpl<>(ranking.subList(from, to), pageable, ranking.size());
    }

    @Override
    @Transactional
    public LeagueStandingDto getMyStanding(long subjectId, YearMonth month, UserProfile user) throws MathtexpediaNotFoundException, MathtexpediaInvalidException, MathtexpediaUnauthorizedException {
        YearMonth period = resolveMonth(month);
        logger.info("Fetching league standing of subjectId: {} for {}, userId: {}", subjectId, period, user.getId());

        checkSubjectExists(subjectId);
        UserAccount account = userAccountService.getOrProvision(user);

        List<LeagueEntryDto> ranking = ranking(subjectId, period);
        Instant startsAt = period.atDay(1).atStartOfDay(ZONE).toInstant();
        Instant endsAt = period.plusMonths(1).atDay(1).atStartOfDay(ZONE).toInstant();

        if (!account.isLeaderboardVisible() || account.getUsername() == null)
            return new LeagueStandingDto(period.toString(), startsAt, endsAt, false, null, null, null, ranking.size());

        return ranking.stream()
                .filter(entry -> entry.getUserId().equals(account.getId()))
                .findFirst()
                .map(entry -> new LeagueStandingDto(period.toString(), startsAt, endsAt, true, entry.getRank(), entry.getScore(), entry.getQuizzesCount(), ranking.size()))
                .orElseGet(() -> new LeagueStandingDto(period.toString(), startsAt, endsAt, true, null, 0.0, 0, ranking.size()));
    }

    @Override
    @Transactional
    public int closeMonth(YearMonth month) {
        Instant from = month.atDay(1).atStartOfDay(ZONE).toInstant();
        Instant to = month.plusMonths(1).atDay(1).atStartOfDay(ZONE).toInstant();

        int closed = 0;
        for (Long subjectId : leagueDataService.getSubjectIdsWithAttempts(from, to)) {
            if (leagueDataService.hasResults(subjectId, month.atDay(1)))
                continue;

            List<LeagueEntryDto> podium = ranking(subjectId, month).stream().limit(PODIUM_SIZE).toList();
            for (LeagueEntryDto entry : podium)
                leagueDataService.saveResult(subjectId, month.atDay(1), entry.getUserId(), entry.getRank(), entry.getScore());
            if (!podium.isEmpty())
                closed++;
        }

        logger.info("League {} closed for {} subjects", month, closed);
        return closed;
    }

    private YearMonth resolveMonth(YearMonth month) throws MathtexpediaInvalidException {
        YearMonth current = YearMonth.now(ZONE);
        if (month == null)
            return current;
        if (month.isAfter(current))
            throw new MathtexpediaInvalidException("The league of a future month does not exist: " + month);
        return month;
    }

    private void checkSubjectExists(long subjectId) throws MathtexpediaNotFoundException {
        if (subjectDataService.getById(subjectId).isEmpty())
            throw new MathtexpediaNotFoundException("Subject not found with id: " + subjectId);
    }

    private List<LeagueEntryDto> ranking(long subjectId, YearMonth month) {
        Instant from = month.atDay(1).atStartOfDay(ZONE).toInstant();
        Instant to = month.plusMonths(1).atDay(1).atStartOfDay(ZONE).toInstant();

        Map<Long, Accumulator> byUser = new LinkedHashMap<>();
        for (LeagueBestScoreRow row : leagueDataService.getBestScores(subjectId, from, to)) {
            Accumulator acc = byUser.computeIfAbsent(row.getUserId(), id -> new Accumulator(row));
            acc.score += row.getBestAdjustedScore();
            acc.quizzes++;
        }

        List<Accumulator> sorted = new ArrayList<>(byUser.values());
        sorted.sort(Comparator.comparingDouble((Accumulator a) -> a.score).reversed()
                .thenComparing(Comparator.comparingInt((Accumulator a) -> a.quizzes).reversed())
                .thenComparingLong(a -> a.row.getUserId()));

        List<LeagueEntryDto> ranking = new ArrayList<>();
        for (int i = 0; i < sorted.size(); i++) {
            Accumulator acc = sorted.get(i);
            ranking.add(new LeagueEntryDto(acc.row.getUserId(), acc.row.getUsername(), acc.row.getAvatarUpdatedAt() != null,
                    acc.row.getAvatarUpdatedAt(), acc.score, acc.quizzes, i + 1));
        }
        return ranking;
    }

    private static final class Accumulator {
        private final LeagueBestScoreRow row;
        private double score;
        private int quizzes;

        private Accumulator(LeagueBestScoreRow row) {
            this.row = row;
        }
    }
}
