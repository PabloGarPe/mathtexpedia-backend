package mathtexpedia.es.api.presentation.tool;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import mathtexpedia.es.api.domain.model.tool.ToolUnitDto;
import mathtexpedia.es.api.infrastructure.application.PublicEndpoint;
import mathtexpedia.es.api.presentation.GenericController;
import mathtexpedia.es.api.service.subjectUnit.SubjectUnitService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Herramientas públicas", description = "Dónde está colocada cada herramienta del frontend, sin necesidad de autenticación. "
        + "El backend no conoce las herramientas: solo guarda los slugs que el admin vincula a cada tema")
@RestController
@RequestMapping("tools")
public class PublicToolController extends GenericController implements PublicEndpoint {

    private final SubjectUnitService subjectUnitService;

    public PublicToolController(SubjectUnitService subjectUnitService) {
        this.subjectUnitService = subjectUnitService;
    }

    @Operation(summary = "Temas en los que está una herramienta",
            description = "Para la ficha de la herramienta. Ordenados por asignatura y posición del tema. Lista vacía si no está en ningún tema o si el slug no existe")
    @ApiResponse(responseCode = "200", description = "Temas de la herramienta")
    @GetMapping("/{slug}/units")
    public List<ToolUnitDto> getToolUnits(
            @Parameter(description = "Slug de la herramienta", required = true, example = "distribucion-normal")
            @PathVariable String slug) {
        logger.trace("Called getToolUnits with slug {}", slug);

        return subjectUnitService.getUnitsByTool(slug);
    }
}
