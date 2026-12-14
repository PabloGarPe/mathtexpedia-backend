package mathtexpedia.es.api.persistence.simulation;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;
import mathtexpedia.es.api.domain.model.simulation.SimulationTopicResultDto;
import mathtexpedia.es.api.persistence.subject.Subject;
import mathtexpedia.es.api.persistence.user.UserAccount;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Simulacro de examen: qué preguntas se sirvieron y cuándo caduca, para corregirlo en el servidor sin fiarse del cliente.
 * No es un {@code QuizAttempt}: no cuenta para las clasificaciones ni para las estadísticas por pregunta.
 */
@Entity
@Table(name = "simulation")
@Data
public class Simulation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @ManyToOne
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    /** Ids de las preguntas servidas, en el orden en que se sirvieron. Sin FK: borrar una pregunta no debe bloquearse. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "question_ids", nullable = false, columnDefinition = "jsonb")
    private List<Long> questionIds = new ArrayList<>();

    @Column(name = "time_limit_minutes")
    private Integer timeLimitMinutes;

    @Column(name = "started_at", nullable = false, updatable = false)
    private Instant startedAt;

    /** Nulo = sin límite de tiempo. */
    @Column(name = "expires_at")
    private Instant expiresAt;

    /** Nulo mientras no se haya entregado. */
    @Column(name = "submitted_at")
    private Instant submittedAt;

    private double score;

    @Column(name = "total_questions", nullable = false)
    private int totalQuestions;

    @Column(name = "correct_answers")
    private int correctAnswers;

    @Column(name = "incorrect_answers")
    private int incorrectAnswers;

    @Column(name = "unanswered_questions")
    private int unansweredQuestions;

    @Column(name = "out_of_time")
    private boolean outOfTime;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<SimulationTopicResultDto> topics = new ArrayList<>();
}
