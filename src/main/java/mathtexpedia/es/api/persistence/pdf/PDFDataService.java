package mathtexpedia.es.api.persistence.pdf;

import mathtexpedia.es.api.domain.model.pdf.PdfKind;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PDFDataService {

    /** Todo el catálogo del tipo indicado. */
    List<PDF> getAll(PdfKind kind);

    Optional<PDF> getPDF(String pdfName);

    /** PDFs de la asignatura del tipo indicado. */
    List<PDF> getAllForSubject(long subjectId, PdfKind kind);

    List<PDF> getGeneralPDFsForSubject(long subjectId);

    List<PDF> getAllForSubjectUnit(long subjectUnitId);

    PDF createPDF(PDF pdf);

    void deletePDF(PDF pdf);

    PDF updatePDF(PDF pdf);

    Optional<PDF> getPDFById(long pdfId);

    List<PDF> getRecent(int limit, PdfKind kind);

    /** Como {@link #getRecent(int, PdfKind)} pero solo de las asignaturas indicadas. */
    List<PDF> getRecentBySubjects(Collection<Long> subjectIds, int limit, PdfKind kind);

    List<PDF> getByIds(Collection<Long> pdfIds);

    Optional<PDF> findByNameAndSubjectId(String name, Long subjectId);

    /** PDFs cuyo fichero todavía no se ha procesado (sin número de páginas). */
    List<PDF> getUnprocessed();

    /**
     * Guarda solo los datos derivados del fichero. No hace nada y devuelve {@code false} si el PDF ya no existe o si
     * han cambiado su fichero o sus páginas de vista previa.
     */
    boolean saveDerivatives(PDF processed);
}
