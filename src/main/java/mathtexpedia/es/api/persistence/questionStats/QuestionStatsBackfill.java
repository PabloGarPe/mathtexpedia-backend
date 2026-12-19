package mathtexpedia.es.api.persistence.questionStats;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Calcula las estadísticas por pregunta a partir de los intentos anteriores a que existieran, contando solo el primer
 * intento de cada usuario en cuestionarios visibles (igual que al enviar un intento nuevo).
 * <p>
 * Solo actúa si la tabla está vacía, así que es idempotente y no duplica contadores en arranques posteriores.
 */
@Component
public class QuestionStatsBackfill implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(QuestionStatsBackfill.class);

    @PersistenceContext
    private EntityManager em;

    private final TransactionTemplate transactionTemplate;

    public QuestionStatsBackfill(TransactionTemplate transactionTemplate) {
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        Integer inserted = transactionTemplate.execute(status -> em.createNativeQuery("""
                INSERT INTO question_option_stats (question_id, option_id, picks)
                SELECT aa.question_id, aa.option_id, COUNT(*)
                FROM attempt_answer aa
                JOIN quiz_attempt qa ON qa.id = aa.attempt_id
                JOIN quiz z ON z.id = qa.quiz_id
                WHERE qa.attempt_number = 1 AND z.visible = true AND aa.option_id IS NOT NULL
                  AND NOT EXISTS (SELECT 1 FROM question_option_stats)
                GROUP BY aa.question_id, aa.option_id
                """).executeUpdate());

        if (inserted != null && inserted > 0)
            logger.info("Backfilled question stats for {} question/option pairs", inserted);
    }
}
