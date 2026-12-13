package mathtexpedia.es.api.domain.model.pdf;

import java.util.List;

/**
 * Lo que se extrae de un PDF al subirlo.
 *
 * @param preview PDF con las primeras páginas, o {@code null} si no corresponde vista previa
 */
public record ProcessedPdf(int pageCount, List<OutlineEntry> outline, byte[] preview) {
}
