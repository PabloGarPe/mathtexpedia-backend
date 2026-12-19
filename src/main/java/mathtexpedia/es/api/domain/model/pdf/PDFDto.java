package mathtexpedia.es.api.domain.model.pdf;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import mathtexpedia.es.api.domain.model.access.AccessLevel;
import mathtexpedia.es.api.domain.model.pdfRating.PdfRatingSummaryDto;
import mathtexpedia.es.api.domain.model.subject.SubjectDto;
import mathtexpedia.es.api.domain.model.subjectUnit.SubjectUnitDto;
import mathtexpedia.es.api.domain.model.userAccount.AuthorDto;

import java.time.Instant;
import java.util.Date;
import java.util.List;

@Data
@AllArgsConstructor
public class PDFDto {

    private Long id;
    private String name;
    private Date lastTimeEdited;
    private String description;
    private SubjectDto subject;
    private SubjectUnitDto subjectUnit;

    @Schema(description = "Nombre público (username) del autor principal. Nulo en PDFs antiguos que aún no tienen autores asignados "
            + "o si el autor no ha completado su perfil", nullable = true, example = "ada_lovelace")
    private String author;

    @ArraySchema(
            arraySchema = @Schema(description = "Nombres públicos de los coautores, en el orden en que se indicaron. Vacío si no hay coautores. "
                    + "Un coautor sin perfil completo aparece como nulo", example = "[\"alan_turing\"]"),
            schema = @Schema(nullable = true))
    private List<String> coauthors;

    @Schema(description = "Autores con su identificador y marca de foto de perfil: el primero es el principal, el resto coautores, "
            + "en el mismo orden que 'author' y 'coauthors'. Vacío en PDFs antiguos sin autores")
    private List<AuthorDto> authors;

    @Schema(description = "Número total de veces que se ha abierto el PDF (todos los usuarios; cada apertura cuenta, aunque sea del mismo usuario). 0 si nunca se ha visto",
            example = "42")
    private long viewCount;

    @Schema(description = "Resumen público de valoraciones (👍/👎). Nunca dice quién votó")
    private PdfRatingSummaryDto rating;

    @Schema(description = "Quién puede ver el PDF completo")
    private AccessLevel accessLevel;

    @Schema(description = "Páginas de vista previa configuradas; 0 = sin vista previa", example = "3")
    private int previewPages;

    @Schema(description = "Si GET /public/pdf/{id}/preview devuelve algo. Es false con previewPages = 0, en PDFs de una página "
            + "o si el fichero no se ha podido procesar")
    private boolean hasPreview;

    @Schema(description = "Resumen público (Markdown + LaTeX)", nullable = true)
    private String summary;

    @Schema(description = "Índice del documento, sacado de los marcadores del PDF. Vacío si no tiene")
    private List<OutlineEntry> outline;

    @Schema(description = "Número de páginas. Nulo si el fichero no se ha podido procesar", nullable = true, example = "12")
    private Integer pageCount;

    @Schema(description = "Palabras clave de la apunte para el buscador (abreviaturas, variantes, profesores…). La web no las muestra, "
            + "pero van en la respuesta de la API y las puede ver cualquiera. Lista vacía si no tiene")
    private List<String> keywords;

    @Schema(description = "Tipo de documento: NOTES (apuntes), EXERCISES (ejercicios resueltos) o EXAM (examen)", example = "NOTES")
    private PdfKind kind;

    @Schema(description = "Curso del examen. Solo en EXAM y si se indicó; nulo en el resto", nullable = true, example = "2024-2025")
    private String academicYear;

    @Schema(description = "Convocatoria del examen en texto corto. Solo en EXAM y si se indicó; nulo en el resto", nullable = true,
            example = "Ordinaria de enero")
    private String examSession;

    @Schema(description = "Si el examen incluye su resolución. Nulo si 'kind' no es EXAM", nullable = true)
    private Boolean hasSolutions;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Última vez que el usuario autenticado abrió el PDF (ISO-8601, UTC). Solo viene en GET /pdf/recent/me; "
            + "en el resto de endpoints no aparece", nullable = true, example = "2026-12-12T16:33:15Z")
    private Instant lastViewedAt;
}
