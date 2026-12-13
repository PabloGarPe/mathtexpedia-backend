package mathtexpedia.es.api.persistence.questionStats;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.Data;

/**
 * Cuántas veces se ha elegido una opción en el primer intento de cada usuario. Es un agregado incremental: se
 * actualiza al enviar el intento para no recalcular en cada consulta. No guarda si la opción es correcta, así que
 * corregir la opción correcta de una pregunta corrige también su porcentaje de acierto con efecto retroactivo.
 * <p>
 * Sin claves foráneas a propósito: es un dato derivado y no debe impedir borrar preguntas ni opciones.
 */
@Entity
@Table(name = "question_option_stats")
@IdClass(QuestionOptionStatsId.class)
@Data
public class QuestionOptionStats {

    @Id
    @Column(name = "question_id")
    private Long questionId;

    @Id
    @Column(name = "option_id")
    private Long optionId;

    @Column(nullable = false)
    private long picks;
}
