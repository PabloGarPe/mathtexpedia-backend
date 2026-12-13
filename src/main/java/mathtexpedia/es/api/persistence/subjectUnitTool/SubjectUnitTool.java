package mathtexpedia.es.api.persistence.subjectUnitTool;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import mathtexpedia.es.api.persistence.subjectUnit.SubjectUnit;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/**
 * Herramienta del frontend colocada en un tema. El backend no conoce las herramientas: solo guarda su slug, que el
 * frontend resuelve contra su registro. Una herramienta puede estar en varios temas y un tema tener varias. Al borrar el
 * tema se borran sus herramientas en la propia base de datos ({@code ON DELETE CASCADE}).
 */
@Getter
@Setter
@Entity
@Table(name = "subject_unit_tool",
        uniqueConstraints = @UniqueConstraint(name = "uk_subject_unit_tool", columnNames = {"subject_unit_id", "tool_slug"}),
        indexes = @Index(name = "idx_subject_unit_tool_slug", columnList = "tool_slug"))
public class SubjectUnitTool {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "subject_unit_id", nullable = false)
    private SubjectUnit subjectUnit;

    @Column(name = "tool_slug", nullable = false, length = 80)
    private String toolSlug;

    /** Orden dentro del tema. */
    @Column(nullable = false)
    private int position;
}
