package mathtexpedia.es.api.presentation.studyPath;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.model.studyPath.StudyPathDto;
import mathtexpedia.es.api.infrastructure.application.PublicEndpoint;
import mathtexpedia.es.api.presentation.GenericController;
import mathtexpedia.es.api.service.studyPath.StudyPathService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Rutas de estudio públicas", description = "Consulta de la ruta de estudio de una asignatura sin autenticación")
@RestController
@RequestMapping("subject")
public class PublicStudyPathController extends GenericController implements PublicEndpoint {

    private final StudyPathService studyPathService;

    public PublicStudyPathController(StudyPathService studyPathService) {
        this.studyPathService = studyPathService;
    }

    @Operation(summary = "Ruta de estudio de una asignatura",
            description = "No incluye los pasos de cuestionarios ni de chuletas ocultos. Los temas sin ruta no aparecen",
            security = { @SecurityRequirement })
    @ApiResponse(responseCode = "200", description = "Ruta obtenida (puede estar vacía)")
    @ApiResponse(responseCode = "404", description = "No existe ninguna asignatura con ese ID")
    @GetMapping("/{subjectId}/study-path")
    public StudyPathDto getStudyPath(
            @Parameter(description = "ID de la asignatura", required = true)
            @PathVariable long subjectId
    ) throws MathtexpediaNotFoundException {
        return studyPathService.getStudyPath(subjectId, false);
    }
}
