package mathtexpedia.es.api.persistence.studyPath;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import mathtexpedia.es.api.persistence.cheatSheet.CheatSheet;
import mathtexpedia.es.api.persistence.pdf.PDF;
import mathtexpedia.es.api.persistence.quiz.Quiz;
import mathtexpedia.es.api.persistence.subject.Subject;
import mathtexpedia.es.api.persistence.subjectUnit.SubjectUnit;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/**
 * Paso de la ruta de estudio de una asignatura. Los borrados de la asignatura, el tema, el PDF, el cuestionario o la chuleta se
 * llevan sus pasos en la propia base de datos ({@code ON DELETE CASCADE}).
 */
@Getter
@Setter
@Entity
@Table(name = "study_path_step", indexes = {
        @Index(name = "idx_study_path_step_subject", columnList = "subject_id"),
        @Index(name = "idx_study_path_step_unit", columnList = "subject_unit_id"),
        @Index(name = "idx_study_path_step_pdf", columnList = "pdf_id"),
        @Index(name = "idx_study_path_step_quiz", columnList = "quiz_id"),
        @Index(name = "idx_study_path_step_cheat_sheet", columnList = "cheat_sheet_id")
})
public class StudyPathStep {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    /** Nulo = cierre de la asignatura (pasos después del último tema). */
    @ManyToOne(fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "subject_unit_id")
    private SubjectUnit subjectUnit;

    /** Orden dentro de su tema o del cierre. */
    @Column(nullable = false)
    private int position;

    /** Nombre de {@code StudyStepKind}. Texto y no enum para que Hibernate no genere un CHECK que {@code ddl-auto=update} no regenera. */
    @Column(nullable = false, length = 20)
    private String kind;

    @ManyToOne(fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "pdf_id")
    private PDF pdf;

    @ManyToOne(fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "quiz_id")
    private Quiz quiz;

    @ManyToOne(fetch = FetchType.LAZY)
    @OnDelete(action = OnDeleteAction.CASCADE)
    @JoinColumn(name = "cheat_sheet_id")
    private CheatSheet cheatSheet;

    /** Solo en simulacros (10-50). */
    @Column(name = "question_count")
    private Integer questionCount;

    /** Solo en simulacros. Nulo = sin límite de tiempo. */
    @Column(name = "time_limit_minutes")
    private Integer timeLimitMinutes;

    @Column(name = "tool_slug", length = 80)
    private String toolSlug;

    @Column(length = 140)
    private String note;

    @Column(name = "is_optional", nullable = false)
    private boolean optional;

    /** Solo en cuestionarios y simulacros. Nulo = nota por defecto. */
    @Column(name = "min_score")
    private Double minScore;
}
