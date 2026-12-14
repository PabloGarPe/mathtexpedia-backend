package mathtexpedia.es.api.domain.model.pdf;

/** Tipo de documento. Comparten visor, valoraciones, comentarios y nivel de acceso. */
public enum PdfKind {
    /** Apuntes. Es el valor de todos los PDFs que ya existían y el que se asume cuando un listado no indica tipo. */
    NOTES,
    /** Ejercicios resueltos. */
    EXERCISES,
    /** Examen, con o sin resolución. Es el único tipo que lleva curso, convocatoria y 'hasSolutions'. */
    EXAM
}
