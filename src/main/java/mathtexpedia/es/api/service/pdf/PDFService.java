package mathtexpedia.es.api.service.pdf;

import mathtexpedia.es.api.domain.exception.MathtexpediaConflictException;
import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaPlanRequiredException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.pdf.CreatePDFDto;
import mathtexpedia.es.api.domain.model.pdf.PDFContent;
import mathtexpedia.es.api.domain.model.pdf.PDFDto;
import mathtexpedia.es.api.domain.model.pdf.PDFPreview;
import mathtexpedia.es.api.domain.model.pdf.PdfKind;
import mathtexpedia.es.api.domain.model.pdf.PdfSort;
import mathtexpedia.es.api.domain.model.pdf.UpdatePDFDto;
import mathtexpedia.es.api.domain.security.UserProfile;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

public interface PDFService {

    /**
     * Todo el catálogo del tipo indicado. Con {@code sort} nulo, en el orden por defecto. En todos los listados un
     * {@code kind} nulo equivale a {@link PdfKind#NOTES}, para no mezclar exámenes en las vistas que no los piden.
     */
    List<PDFDto> getPDFs(PdfSort sort, PdfKind kind);

    /**
     * Contenido completo, si el nivel de acceso del PDF lo permite.
     *
     * @param user usuario autenticado o {@code null} si la petición es anónima
     */
    PDFContent getPDFContent(long pdfId, UserProfile user) throws MathtexpediaNotFoundException,
            MathtexpediaUnauthorizedException, MathtexpediaPlanRequiredException;

    PDFDto getPDF(long pdfId) throws MathtexpediaNotFoundException;

    /** Lanza {@link MathtexpediaNotFoundException} si el PDF no existe o no tiene vista previa. */
    PDFPreview getPreview(long pdfId) throws MathtexpediaNotFoundException;

    List<PDFDto> getRecentPDFs(Integer limit, PdfKind kind);

    /** Los PDFs más recientes de las asignaturas a las que está suscrito el usuario (vacío si no tiene suscripciones). */
    List<PDFDto> getRecentPDFsForSubscriber(UserProfile user, Integer limit, PdfKind kind) throws MathtexpediaUnauthorizedException;

    List<PDFDto> getTopViewedPDFs(Integer limit, PdfKind kind);

    List<PDFDto> getTopViewedPDFsForUser(UserProfile user, Integer limit, PdfKind kind) throws MathtexpediaUnauthorizedException;

    List<PDFDto> getRecentlyViewedPDFsForUser(UserProfile user, Integer limit, PdfKind kind) throws MathtexpediaUnauthorizedException;

    /** Los mejor valorados: al menos 3 votos y más 👍 que 👎, por puntuación de mayor a menor. Vacío si ninguno cumple. */
    List<PDFDto> getTopRatedPDFs(Integer limit, PdfKind kind);

    List<PDFDto> getPDFsBySubjectUnit(long subjectUnitId) throws MathtexpediaNotFoundException;

    /** PDFs de la asignatura del tipo indicado. Con {@code sort} nulo, en el orden por defecto. */
    List<PDFDto> getPDFsBySubject(long subjectId, PdfSort sort, PdfKind kind) throws MathtexpediaNotFoundException;

    PDFDto createPDF(CreatePDFDto dto, MultipartFile file)
            throws MathtexpediaConflictException, MathtexpediaNotFoundException, MathtexpediaInvalidException;

    PDFDto updatePDF(long pdfId, UpdatePDFDto dto, MultipartFile file)
            throws MathtexpediaNotFoundException, MathtexpediaConflictException, MathtexpediaInvalidException;

    void deletePDF(long pdfId) throws MathtexpediaNotFoundException;
}