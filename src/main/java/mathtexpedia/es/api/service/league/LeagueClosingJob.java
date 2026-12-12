package mathtexpedia.es.api.service.league;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.YearMonth;

/**
 * Cierra la liga del mes que acaba de terminar guardando su podio, que es lo que da las insignias de liga.
 * Corre los tres primeros días de cada mes por si falla o la aplicación está caída el primero; cerrar es idempotente.
 */
@Component
public class LeagueClosingJob {

    private static final Logger logger = LoggerFactory.getLogger(LeagueClosingJob.class);

    private final LeagueService leagueService;

    public LeagueClosingJob(LeagueService leagueService) {
        this.leagueService = leagueService;
    }

    @Scheduled(cron = "${leagues.close.cron:0 15 3 1-3 * *}", zone = "Europe/Madrid")
    public void closePreviousMonth() {
        try {
            leagueService.closeMonth(YearMonth.now(LeagueServiceImpl.ZONE).minusMonths(1));
        } catch (RuntimeException e) {
            logger.error("Error closing the league of the previous month", e);
        }
    }
}
