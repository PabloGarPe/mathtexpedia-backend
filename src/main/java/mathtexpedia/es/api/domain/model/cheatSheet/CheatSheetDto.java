package mathtexpedia.es.api.domain.model.cheatSheet;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import mathtexpedia.es.api.domain.model.access.AccessLevel;
import mathtexpedia.es.api.domain.model.subject.SubjectDto;
import mathtexpedia.es.api.domain.model.subjectUnit.SubjectUnitDto;

import java.time.Instant;
import java.util.List;

@Data
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Chuleta. El listado lleva solo los metadatos; la ficha pública añade 'index'; la lectura completa añade 'sections'")
public class CheatSheetDto {

    @Schema(description = "Identificador de la chuleta", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Schema(description = "Título de la chuleta")
    private String title;

    @Schema(description = "Descripción corta", nullable = true)
    private String description;

    @Schema(description = "Asignatura de la chuleta")
    private SubjectDto subject;

    @Schema(description = "Tema de la chuleta. Nulo si es de toda la asignatura", nullable = true)
    private SubjectUnitDto subjectUnit;

    @Schema(description = "Si la chuleta es visible para los usuarios. Las ocultas solo las ve un administrador")
    private boolean visible;

    @Schema(description = "Quién puede leerla entera: PUBLIC (cualquiera), REGISTERED (con sesión) o PREMIUM (con plan; de momento solo administradores)")
    private AccessLevel accessLevel;

    @Schema(description = "Fecha de última edición", accessMode = Schema.AccessMode.READ_ONLY)
    private Instant lastTimeEdited;

    @Schema(description = "Fecha de la primera publicación. Nula si nunca se ha publicado", nullable = true, accessMode = Schema.AccessMode.READ_ONLY)
    private Instant publishedAt;

    @Schema(description = "Número de secciones", example = "4")
    private int sectionCount;

    @Schema(description = "Índice: títulos de las secciones, en orden. Solo en la ficha pública y en la lectura completa", nullable = true)
    private List<String> index;

    @Schema(description = "Secciones con todos sus bloques. Solo en la lectura completa", nullable = true)
    private List<CheatSheetSection> sections;
}
