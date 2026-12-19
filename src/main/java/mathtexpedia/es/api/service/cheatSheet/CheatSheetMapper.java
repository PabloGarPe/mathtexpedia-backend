package mathtexpedia.es.api.service.cheatSheet;

import mathtexpedia.es.api.domain.model.cheatSheet.CheatSheetDto;
import mathtexpedia.es.api.persistence.cheatSheet.CheatSheet;
import mathtexpedia.es.api.service.subject.SubjectMapper;
import mathtexpedia.es.api.service.subjectUnit.SubjectUnitMapper;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CheatSheetMapper {

    private final SubjectMapper subjectMapper;
    private final SubjectUnitMapper subjectUnitMapper;

    public CheatSheetMapper(SubjectMapper subjectMapper, SubjectUnitMapper subjectUnitMapper) {
        this.subjectMapper = subjectMapper;
        this.subjectUnitMapper = subjectUnitMapper;
    }

    /** Solo metadatos: la forma del listado. */
    public CheatSheetDto toListDto(CheatSheet sheet) {
        return build(sheet, null, null);
    }

    /** Metadatos más el índice (títulos de sección): la ficha pública. */
    public CheatSheetDto toIndexDto(CheatSheet sheet) {
        return build(sheet, sheet.getSections().stream().map(section -> section.title()).toList(), null);
    }

    /** Todo, con las secciones y sus bloques. */
    public CheatSheetDto toFullDto(CheatSheet sheet) {
        return build(sheet, sheet.getSections().stream().map(section -> section.title()).toList(), List.copyOf(sheet.getSections()));
    }

    private CheatSheetDto build(CheatSheet sheet, List<String> index, List<mathtexpedia.es.api.domain.model.cheatSheet.CheatSheetSection> sections) {
        return new CheatSheetDto(
                sheet.getId(),
                sheet.getTitle(),
                sheet.getDescription(),
                subjectMapper.toDto(sheet.getSubject()),
                sheet.getSubjectUnit() != null ? subjectUnitMapper.toDto(sheet.getSubjectUnit()) : null,
                sheet.isVisible(),
                sheet.getAccessLevel(),
                sheet.getLastTimeEdited(),
                sheet.getPublishedAt(),
                sheet.getSections().size(),
                index,
                sections
        );
    }
}
