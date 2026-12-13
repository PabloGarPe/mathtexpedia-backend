package mathtexpedia.es.api.persistence.pdf;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import mathtexpedia.es.api.domain.model.pdf.OutlineEntry;
import mathtexpedia.es.api.persistence.subject.Subject;
import mathtexpedia.es.api.persistence.subjectUnit.SubjectUnit;
import mathtexpedia.es.api.persistence.user.UserAccount;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Table(uniqueConstraints = {
        @UniqueConstraint(name = "uk_pdf_name_subject", columnNames = {"name", "subject_id"})
})
public class PDF {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @JsonProperty("pdf_id")
    private long id;

    @NotBlank
    @JsonProperty("pdf_name")
    private String name;

    @JsonIgnore
    @Column(name = "s3_key")
    private String s3Key;

    @JsonProperty("pdf_last_time_edited")
    private Date lastTimeEdited;

    @JsonProperty("pdf_description")
    private String description;

    /** Texto y no enum para que Hibernate no genere un CHECK que {@code ddl-auto=update} no regenera. */
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    @Column(name = "access_level", nullable = false, length = 20)
    @ColumnDefault("'REGISTERED'")
    private String accessLevelName = mathtexpedia.es.api.domain.model.access.AccessLevel.REGISTERED.name();

    /** Páginas que se piden para la vista previa; 0 = sin vista previa. */
    @Column(name = "preview_pages", nullable = false)
    @ColumnDefault("3")
    private int previewPages = 3;

    @Column(length = 2000)
    private String summary;

    /** Palabras clave para el buscador. Se muestran en la API, no en la web. El default hace que las filas existentes queden vacías. */
    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "keywords", nullable = false, columnDefinition = "text[] not null default '{}'")
    private List<String> keywords = new ArrayList<>();

    /** Nulo mientras no se haya podido procesar el fichero. */
    @Column(name = "page_count")
    private Integer pageCount;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<OutlineEntry> outline;

    @JsonIgnore
    @Column(name = "preview_s3_key")
    private String previewS3Key;

    public mathtexpedia.es.api.domain.model.access.AccessLevel getAccessLevel() {
        return mathtexpedia.es.api.domain.model.access.AccessLevel.valueOf(accessLevelName);
    }

    public void setAccessLevel(mathtexpedia.es.api.domain.model.access.AccessLevel accessLevel) {
        this.accessLevelName = accessLevel.name();
    }

    @ManyToOne
    @JoinColumn(name ="subject_id", nullable = false)
    private Subject subject;

    @ManyToOne
    @JoinColumn(name = "subject_unit_id")
    private SubjectUnit subjectUnit;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "pdf_author",
            joinColumns = @JoinColumn(name = "pdf_id"),
            inverseJoinColumns = @JoinColumn(name = "user_account_id")
    )
    @OrderColumn(name = "author_order")
    private List<UserAccount> authors = new ArrayList<>();
}
