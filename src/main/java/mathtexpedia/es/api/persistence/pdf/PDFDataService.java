package mathtexpedia.es.api.persistence.pdf;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PDFDataService {

    List<PDF> getAll();

    Optional<PDF> getPDF(String pdfName);

    List<PDF> getAllForSubject(long subjectId);

    List<PDF> getGeneralPDFsForSubject(long subjectId);

    List<PDF> getAllForSubjectUnit(long subjectUnitId);

    PDF createPDF(PDF pdf);

    void deletePDF(PDF pdf);

    PDF updatePDF(PDF pdf);

    Optional<PDF> getPDFById(long pdfId);

    List<PDF> getRecent(int limit);

    /** Como {@link #getRecent(int)} pero solo de las asignaturas indicadas. */
    List<PDF> getRecentBySubjects(Collection<Long> subjectIds, int limit);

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
