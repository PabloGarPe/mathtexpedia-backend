package mathtexpedia.es.api.persistence.userEvent;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import mathtexpedia.es.api.domain.model.userEvent.EventType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Hibernate crea un CHECK con los valores de {@link EventType} al crear la tabla {@code user_event}, y
 * {@code ddl-auto=update} no lo vuelve a generar: un tipo de evento añadido después fallaría al insertarse (y
 * {@code UserEventService} se traga el error, así que el evento se perdería sin ruido). Aquí se reescribe el CHECK con
 * los valores actuales.
 * <p>
 * Es idempotente y barato en cada arranque. Los valores son nombres de enum, no entrada de usuario.
 */
@Component
public class UserEventTypeConstraintMigration implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(UserEventTypeConstraintMigration.class);
    private static final String CONSTRAINT = "user_event_event_type_check";

    @PersistenceContext
    private EntityManager em;

    private final TransactionTemplate transactionTemplate;

    public UserEventTypeConstraintMigration(TransactionTemplate transactionTemplate) {
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        String values = Arrays.stream(EventType.values())
                .map(type -> "'" + type.name() + "'")
                .collect(Collectors.joining(", "));

        transactionTemplate.executeWithoutResult(status -> {
            em.createNativeQuery("ALTER TABLE user_event DROP CONSTRAINT IF EXISTS " + CONSTRAINT).executeUpdate();
            em.createNativeQuery("ALTER TABLE user_event ADD CONSTRAINT " + CONSTRAINT
                    + " CHECK (event_type IN (" + values + "))").executeUpdate();
        });

        logger.info("Rewrote {} with the event types: {}", CONSTRAINT, values);
    }
}
