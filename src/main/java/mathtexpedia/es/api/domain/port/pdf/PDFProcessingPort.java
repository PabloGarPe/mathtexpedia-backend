package mathtexpedia.es.api.domain.port.pdf;

import mathtexpedia.es.api.domain.model.pdf.ProcessedPdf;

public interface PDFProcessingPort {

    /**
     * Cuenta las páginas, extrae el índice y genera la vista previa. La vista previa nunca incluye todas las páginas:
     * como mucho {@code pageCount - 1}.
     *
     * @throws RuntimeException si el PDF no se puede leer
     */
    ProcessedPdf process(byte[] pdf, int previewPages);
}
