package mathtexpedia.es.api.service.pdf;

import mathtexpedia.es.api.domain.model.pdf.PDFContent;
import mathtexpedia.es.api.domain.port.pdf.PDFStoragePort;
import mathtexpedia.es.api.persistence.pdf.PDF;
import mathtexpedia.es.api.persistence.pdf.PDFDataService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * Procesa al arrancar los PDFs que no tienen datos derivados (los subidos antes de que existieran). Va en un hilo aparte
 * para no retrasar el arranque; los que fallen se reintentan en el siguiente.
 */
@Component
public class PDFBackfill {

    private static final Logger logger = LoggerFactory.getLogger(PDFBackfill.class);

    private final PDFDataService pdfDataService;
    private final PDFStoragePort storagePort;
    private final PDFDerivatives derivatives;

    public PDFBackfill(PDFDataService pdfDataService, PDFStoragePort storagePort, PDFDerivatives derivatives) {
        this.pdfDataService = pdfDataService;
        this.storagePort = storagePort;
        this.derivatives = derivatives;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        Thread.ofVirtual().name("pdf-backfill").start(this::run);
    }

    void run() {
        List<PDF> pending = pdfDataService.getUnprocessed();
        if (pending.isEmpty())
            return;

        logger.info("Processing {} PDFs without page count, outline or preview", pending.size());
        pending.forEach(this::process);
        logger.info("PDF backfill finished");
    }

    private void process(PDF pdf) {
        try {
            PDFContent content = storagePort.download(pdf.getS3Key()).orElse(null);
            if (content == null) {
                logger.warn("PDF {} exists in DB but not in S3 (key {})", pdf.getId(), pdf.getS3Key());
                return;
            }

            try (InputStream in = content.stream()) {
                derivatives.generate(pdf, in.readAllBytes());
            }

            // Si mientras tanto se ha reemplazado o borrado el PDF, lo generado ya no vale
            if (pdf.getPageCount() != null && !pdfDataService.saveDerivatives(pdf) && pdf.getPreviewS3Key() != null)
                storagePort.delete(pdf.getPreviewS3Key());
        } catch (IOException | RuntimeException e) {
            logger.warn("Could not backfill PDF {}", pdf.getId(), e);
        }
    }
}
