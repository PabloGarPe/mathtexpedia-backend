package mathtexpedia.es.api.domain.model.studyPath;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
public class SaveStudyPathDto {

    @Schema(description = "Pasos en orden. Una lista vacía quita la ruta", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<SaveStudyPathStepDto> steps;
}
