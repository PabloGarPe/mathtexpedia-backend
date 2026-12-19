package mathtexpedia.es.api.persistence.userEvent;

import mathtexpedia.es.api.domain.model.pdf.PdfKind;
import mathtexpedia.es.api.domain.model.userEvent.EventType;
import mathtexpedia.es.api.persistence.user.UserAccount;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface UserEventDataService {

    void record(UserAccount user, EventType type, String payload);

    Map<Long, Long> countPdfViews(Collection<Long> pdfIds);

    /** Los PDFs más vistos del tipo indicado. */
    List<Long> getTopViewedPdfIds(int limit, PdfKind kind);

    List<Long> getTopViewedPdfIdsByUser(long userAccountId, int limit, PdfKind kind);

    /**
     * PDFs que el usuario ha abierto, del abierto más recientemente al más antiguo, sin repetir, con la fecha de su
     * última apertura. Solo cuenta PDFs del tipo indicado que siguen existiendo. El mapa conserva ese orden.
     */
    Map<Long, Instant> getRecentPdfViewsByUser(long userAccountId, int limit, PdfKind kind);

    /** Última vez que el usuario abrió cada PDF indicado. Los que no ha abierto no aparecen en el mapa. */
    Map<Long, Instant> getLastPdfViews(long userAccountId, Collection<Long> pdfIds);

    /** Última vez que el usuario abrió cada chuleta indicada. Las que no ha abierto no aparecen en el mapa. */
    Map<Long, Instant> getLastCheatSheetViews(long userAccountId, Collection<Long> cheatSheetIds);

    /** Si el usuario ha abierto el PDF al menos una vez. */
    boolean hasViewedPdf(long userAccountId, long pdfId);

}
