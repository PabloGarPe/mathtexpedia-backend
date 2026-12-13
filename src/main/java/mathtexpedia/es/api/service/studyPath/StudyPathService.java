package mathtexpedia.es.api.service.studyPath;

import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.studyPath.*;
import mathtexpedia.es.api.domain.security.UserProfile;

import java.util.List;

public interface StudyPathService {

    StudyPathDto getStudyPath(long subjectId, boolean includeHidden) throws MathtexpediaNotFoundException;

    StudyPathStepsDto replaceUnitPath(long subjectUnitId, SaveStudyPathDto dto)
            throws MathtexpediaNotFoundException, MathtexpediaInvalidException;

    StudyPathStepsDto replaceClosingPath(long subjectId, SaveStudyPathDto dto)
            throws MathtexpediaNotFoundException, MathtexpediaInvalidException;

    StudyPathProgressDto getProgress(long subjectId, UserProfile user)
            throws MathtexpediaNotFoundException, MathtexpediaUnauthorizedException;

    /** Resumen de las asignaturas indicadas que tienen ruta; las demás no aparecen. */
    List<StudyPathSummaryDto> getSummaries(List<Long> subjectIds, UserProfile user)
            throws MathtexpediaInvalidException, MathtexpediaUnauthorizedException;
}
