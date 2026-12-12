package mathtexpedia.es.api.persistence.userBadge;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import mathtexpedia.es.api.domain.model.badge.Badge;
import mathtexpedia.es.api.persistence.user.UserAccount;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.Instant;

/**
 * Insignia conseguida por un usuario. Se guarda para que no se pierda si desaparece lo que la originó
 * (por ejemplo, al borrar un cuestionario se borran sus intentos).
 */
@Getter
@Setter
@Entity
@Table(name = "user_badge",
        uniqueConstraints = @UniqueConstraint(name = "uk_user_badge", columnNames = {"user_id", "badge"}))
public class UserBadge {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount userAccount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 48)
    private Badge badge;

    @Column(name = "unlocked_at", nullable = false, updatable = false)
    private Instant unlockedAt;
}
