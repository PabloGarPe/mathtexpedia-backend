package mathtexpedia.es.api.persistence.cheatSheet;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import mathtexpedia.es.api.domain.model.cheatSheet.CheatSheetSection;
import mathtexpedia.es.api.persistence.subject.Subject;
import mathtexpedia.es.api.persistence.subjectUnit.SubjectUnit;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Resumen de una página de una asignatura o de uno de sus temas. Las secciones se guardan como jsonb porque siempre se leen enteras. */
@Entity
@Table(name = "cheat_sheet")
@Data
public class CheatSheet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(length = 500)
    private String description;

    @ManyToOne
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    /** Nulo = chuleta de toda la asignatura. */
    @ManyToOne
    @JoinColumn(name = "subject_unit_id")
    private SubjectUnit subjectUnit;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private List<CheatSheetSection> sections = new ArrayList<>();

    /** Nacen ocultas, como los cuestionarios. */
    @Column(nullable = false)
    private boolean visible;

    /** Texto y no enum para que Hibernate no genere un CHECK que {@code ddl-auto=update} no regenera. */
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    @Column(name = "access_level", nullable = false, length = 20)
    @ColumnDefault("'REGISTERED'")
    private String accessLevelName = mathtexpedia.es.api.domain.model.access.AccessLevel.REGISTERED.name();

    @Column(name = "last_time_edited")
    private Instant lastTimeEdited;

    /** Primera vez que se hizo visible. */
    @Column(name = "published_at")
    private Instant publishedAt;

    public mathtexpedia.es.api.domain.model.access.AccessLevel getAccessLevel() {
        return mathtexpedia.es.api.domain.model.access.AccessLevel.valueOf(accessLevelName);
    }

    public void setAccessLevel(mathtexpedia.es.api.domain.model.access.AccessLevel accessLevel) {
        this.accessLevelName = accessLevel.name();
    }
}
