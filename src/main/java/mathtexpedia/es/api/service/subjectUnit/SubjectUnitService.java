package mathtexpedia.es.api.service.subjectUnit;

import mathtexpedia.es.api.domain.exception.MathtexpediaConflictException;
import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.model.subjectUnit.CreateSubjectUnitDto;
import mathtexpedia.es.api.domain.model.subjectUnit.SetSubjectUnitToolsDto;
import mathtexpedia.es.api.domain.model.subjectUnit.SubjectUnitDetailDto;
import mathtexpedia.es.api.domain.model.tool.ToolUnitDto;
import mathtexpedia.es.api.domain.model.subjectUnit.UpdateSubjectUnitDto;

import java.util.List;
import java.util.Optional;

public interface SubjectUnitService {

    List<SubjectUnitDetailDto> getSubjectsUnitsBySubjectId(long subjectId) throws MathtexpediaNotFoundException;

    Optional<SubjectUnitDetailDto> getSubjectUnit(long id);

    SubjectUnitDetailDto create(CreateSubjectUnitDto dto, long subjectId) throws MathtexpediaNotFoundException, MathtexpediaConflictException;

    void delete(long id) throws MathtexpediaNotFoundException, MathtexpediaConflictException;

    SubjectUnitDetailDto update(long id, UpdateSubjectUnitDto dto) throws MathtexpediaNotFoundException, MathtexpediaConflictException;

    /**
     * Reemplaza las herramientas del tema (una lista vacía quita todas).
     *
     * @throws mathtexpedia.es.api.domain.exception.MathtexpediaInvalidFieldException si algún slug no es válido o hay demasiados
     */
    SubjectUnitDetailDto setTools(long id, SetSubjectUnitToolsDto dto) throws MathtexpediaNotFoundException, MathtexpediaInvalidException;

    /** Temas en los que está la herramienta con ese slug. Lista vacía si no está en ninguno (el backend no conoce las herramientas). */
    List<ToolUnitDto> getUnitsByTool(String toolSlug);
}
