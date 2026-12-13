package mathtexpedia.es.api.service.pdf;

import mathtexpedia.es.api.domain.model.pdf.ProcessedPdf;
import mathtexpedia.es.api.domain.port.pdf.PDFProcessingPort;
import mathtexpedia.es.api.domain.port.pdf.PDFStoragePort;
import mathtexpedia.es.api.persistence.pdf.PDF;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.util.UUID;

/** Rellena los datos de un PDF que salen de su contenido: número de páginas, índice y vista previa. */
@Component
public class PDFDerivatives {

    private static final Logger logger = LoggerFactory.getLogger(PDFDerivatives.class);
    private static final String PREVIEW_PREFIX = "previews/";

    private final PDFProcessingPort processingPort;
    private final PDFStoragePort storagePort;

    public PDFDerivatives(PDFProcessingPort processingPort, PDFStoragePort storagePort) {
        this.processingPort = processingPort;
        this.storagePort = storagePort;
    }

    /**
     * Sustituye los datos derivados de {@code pdf} a partir de {@code content} y sube la vista previa con una clave nueva.
     * No borra la anterior ni guarda la entidad. Si el PDF no se puede leer, los deja vacíos: no impide subirlo.
     */
    public void generate(PDF pdf, byte[] content) {
        clear(pdf);

        ProcessedPdf processed;
        try {
            processed = processingPort.process(content, pdf.getPreviewPages());
        } catch (RuntimeException e) {
            logger.warn("Could not process PDF '{}' (no preview, outline or page count)", pdf.getName(), e);
            return;
        }

        pdf.setPageCount(processed.pageCount());
        pdf.setOutline(processed.outline());

        if (processed.preview() != null) {
            String key = PREVIEW_PREFIX + UUID.randomUUID() + ".pdf";
            storagePort.upload(key, new ByteArrayInputStream(processed.preview()), processed.preview().length);
            pdf.setPreviewS3Key(key);
        }
    }

    public void clear(PDF pdf) {
        pdf.setPageCount(null);
        pdf.setOutline(null);
        pdf.setPreviewS3Key(null);
    }
}
