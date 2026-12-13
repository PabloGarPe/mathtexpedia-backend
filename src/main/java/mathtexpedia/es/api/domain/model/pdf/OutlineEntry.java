package mathtexpedia.es.api.domain.model.pdf;

/** Título de sección del índice de un PDF. {@code level} empieza en 1. */
public record OutlineEntry(String title, int level) {
}
