package mathtexpedia.es.api.domain.model.pdf;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Vista previa de un PDF. El contenido se abre bajo demanda para poder responder 304 sin descargarlo.
 *
 * @param version cambia cada vez que se regenera la vista previa
 */
public record PDFPreview(String version, Supplier<Optional<PDFContent>> content) {
}
