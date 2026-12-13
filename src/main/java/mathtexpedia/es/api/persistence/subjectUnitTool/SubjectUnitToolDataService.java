package mathtexpedia.es.api.persistence.subjectUnitTool;

import mathtexpedia.es.api.domain.model.tool.ToolUnitDto;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface SubjectUnitToolDataService {

    /** Slugs de las herramientas de cada tema, en su orden. Los temas sin herramientas no aparecen en el mapa. */
    Map<Long, List<String>> getSlugsByUnitIds(Collection<Long> unitIds);

    /** Temas en los que está la herramienta, por asignatura y posición del tema. */
    List<ToolUnitDto> getUnitsBySlug(String toolSlug);

    /** Reemplaza todas las herramientas del tema; el orden de la lista es su posición. */
    void replaceForUnit(long unitId, List<String> toolSlugs);
}
