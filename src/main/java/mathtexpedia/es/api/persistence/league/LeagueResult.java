package mathtexpedia.es.api.persistence.league;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import mathtexpedia.es.api.persistence.subject.Subject;
import mathtexpedia.es.api.persistence.user.UserAccount;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDate;

/** Podio (puestos 1 a 3) de la liga de una asignatura en un mes ya cerrado. */
@Getter
@Setter
@Entity
@Table(name = "league_result",
        uniqueConstraints = @UniqueConstraint(name = "uk_league_result", columnNames = {"subject_id", "month", "user_id"}))
public class LeagueResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount userAccount;

    /** Primer día del mes de la liga. */
    @Column(nullable = false)
    private LocalDate month;

    /** Puesto final, de 1 a 3. */
    @Column(nullable = false)
    private int place;

    @Column(nullable = false)
    private double score;
}
