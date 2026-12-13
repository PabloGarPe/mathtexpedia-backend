package mathtexpedia.es.api.persistence.questionStats;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuestionOptionStatsId implements Serializable {

    private Long questionId;
    private Long optionId;
}
