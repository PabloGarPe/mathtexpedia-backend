package mathtexpedia.es.api.persistence.cheatSheet;

import java.util.List;
import java.util.Optional;

public interface CheatSheetDataService {

    Optional<CheatSheet> getById(long id);

    /**
     * Chuletas por orden de título. Sin filtros, todas.
     *
     * @param subjectId     solo las de esa asignatura (nulo = sin filtrar)
     * @param subjectUnitId solo las de ese tema (nulo = sin filtrar)
     * @param visibleOnly   si es true, excluye las ocultas
     */
    List<CheatSheet> getAll(Long subjectId, Long subjectUnitId, boolean visibleOnly);

    boolean existsBySubjectId(long subjectId);

    boolean existsBySubjectUnitId(long subjectUnitId);

    CheatSheet create(CheatSheet cheatSheet);

    CheatSheet update(CheatSheet cheatSheet);

    void delete(CheatSheet cheatSheet);
}
