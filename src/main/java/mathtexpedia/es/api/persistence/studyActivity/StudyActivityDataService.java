package mathtexpedia.es.api.persistence.studyActivity;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Actividad de estudio, a partir de lo que ya se registra: cuestionarios entregados y PDFs abiertos. Los días van en
 * hora de Madrid, que es la que decide dónde acaba un día para la racha.
 */
public interface StudyActivityDataService {

    /** Días distintos con actividad del usuario, del más antiguo al más reciente. */
    List<LocalDate> getStudyDays(long userId);

    /** Usuarios con actividad en el día dado. */
    Set<Long> getUserIdsWithStudyOn(LocalDate day);
}
