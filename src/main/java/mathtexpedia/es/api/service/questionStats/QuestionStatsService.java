package mathtexpedia.es.api.service.questionStats;

import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.model.questionStats.QuestionStatsDto;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface QuestionStatsService {

    /** Respuestas mínimas que debe tener una pregunta para publicar su porcentaje de acierto. */
    int MIN_ANSWERS = 10;

    /**
     * Suma al agregado las respuestas de un intento. Hay que llamarlo solo con el primer intento del usuario en el
     * cuestionario, para que repetirlo no infle los datos.
     *
     * @param selectedOptionByQuestion opción elegida por pregunta; las no respondidas (valor null) no cuentan
     */
    void recordFirstAttempt(Map<Long, Long> selectedOptionByQuestion);

    /**
     * Porcentaje de acierto (0-100) de cada pregunta. Las preguntas con menos de {@link #MIN_ANSWERS} respuestas, o sin
     * ninguna, no aparecen en el mapa.
     */
    Map<Long, Double> getSuccessRates(Collection<Long> questionIds);

    /** Estadísticas de todas las preguntas de un cuestionario, de la más fallada a la más acertada. */
    List<QuestionStatsDto> getQuizStats(long quizId) throws MathtexpediaNotFoundException;
}
