package mathtexpedia.es.api.domain.model.quizAttempt;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import mathtexpedia.es.api.domain.model.option.OptionForAttemptDto;
import mathtexpedia.es.api.domain.model.question.QuestionType;

import java.util.List;

/** Pregunta de un repaso de fallos: lo mismo que en un intento normal, más el cuestionario del que viene. */
@Data
@AllArgsConstructor
public class ReviewQuestionDto {

    private Long id;
    private String text;
    private QuestionType type;
    private int position;

    @Schema(description = "Id del cuestionario de origen de la pregunta", example = "12")
    private Long quizId;

    @Schema(description = "Nombre del cuestionario de origen de la pregunta", example = "Matrices y determinantes")
    private String quizName;

    private List<OptionForAttemptDto> options;
}
