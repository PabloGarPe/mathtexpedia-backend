package mathtexpedia.es.api.service.pdf;

import jakarta.persistence.PersistenceException;
import mathtexpedia.es.api.domain.exception.MathtexpediaConflictException;
import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaPlanRequiredException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.event.PdfAuthorsAddedEvent;
import mathtexpedia.es.api.domain.event.PdfCreatedEvent;
import mathtexpedia.es.api.domain.event.PdfFileReplacedEvent;
import mathtexpedia.es.api.domain.event.ResourceDeletedEvent;
import mathtexpedia.es.api.domain.model.notification.ResourceType;
import mathtexpedia.es.api.domain.model.pdf.CreatePDFDto;
import mathtexpedia.es.api.domain.model.pdf.PDFContent;
import mathtexpedia.es.api.domain.model.pdf.PDFDto;
import mathtexpedia.es.api.domain.model.pdf.PDFPreview;
import mathtexpedia.es.api.domain.model.pdf.PdfKind;
import mathtexpedia.es.api.domain.model.pdf.PdfSort;
import mathtexpedia.es.api.domain.model.pdfRating.PdfRatingSummaryDto;
import mathtexpedia.es.api.domain.model.pdf.UpdatePDFDto;
import mathtexpedia.es.api.domain.model.userEvent.EventType;
import mathtexpedia.es.api.domain.port.pdf.PDFStoragePort;
import mathtexpedia.es.api.domain.security.UserProfile;
import mathtexpedia.es.api.infrastructure.security.CurrentUser;
import mathtexpedia.es.api.persistence.pdf.PDF;
import mathtexpedia.es.api.service.keyword.Keywords;
import mathtexpedia.es.api.persistence.pdf.PDFDataService;
import mathtexpedia.es.api.persistence.pdfRating.PdfRatingDataService;
import mathtexpedia.es.api.persistence.subject.Subject;
import mathtexpedia.es.api.persistence.studyPath.StudyPathDataService;
import mathtexpedia.es.api.persistence.subject.SubjectDataService;
import mathtexpedia.es.api.persistence.subjectSubscription.SubjectSubscriptionDataService;
import mathtexpedia.es.api.persistence.subjectUnit.SubjectUnit;
import mathtexpedia.es.api.persistence.subjectUnit.SubjectUnitDataService;
import mathtexpedia.es.api.persistence.user.UserAccount;
import mathtexpedia.es.api.persistence.user.UserAccountDataService;
import mathtexpedia.es.api.persistence.userEvent.UserEventDataService;
import mathtexpedia.es.api.service.access.AccessPolicy;
import mathtexpedia.es.api.service.pdfRating.PdfRatingService;
import mathtexpedia.es.api.service.userAccount.UserAccountService;
import mathtexpedia.es.api.service.userEvent.UserEventService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.time.Instant;
import java.util.*;

@Service
public class PDFServiceImpl implements PDFService {

    private static final Logger logger = LoggerFactory.getLogger(PDFServiceImpl.class);

    private static final String PDF_CONTENT_TYPE = "application/pdf";
    private static final byte[] PDF_MAGIC = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final String KEY_PREFIX = "pdfs/";
    private static final int DEFAULT_FEED_LIMIT = 10;
    private static final int MAX_FEED_LIMIT = 20;
    private static final int MIN_TOP_RATED_VOTES = 3;

    private final PDFDataService pdfDataService;
    private final SubjectUnitDataService subjectUnitDataService;
    private final SubjectDataService subjectDataService;
    private final PDFMapper pdfMapper;
    private final UserEventService userEventService;
    private final UserAccountService userAccountService;
    private final UserAccountDataService userAccountDataService;
    private final PDFStoragePort pdfStoragePort;
    private final UserEventDataService userEventDataService;
    private final SubjectSubscriptionDataService subscriptionDataService;
    private final PdfRatingService pdfRatingService;
    private final PdfRatingDataService pdfRatingDataService;
    private final ApplicationEventPublisher eventPublisher;
    private final CurrentUser currentUser;
    private final AccessPolicy accessPolicy;
    private final PDFDerivatives derivatives;
    private final StudyPathDataService studyPathDataService;

    public PDFServiceImpl(
            PDFDataService pdfDataService,
            SubjectUnitDataService subjectUnitDataService,
            SubjectDataService subjectDataService,
            PDFMapper pdfMapper,
            UserEventService userEventService,
            UserAccountService userAccountService,
            UserAccountDataService userAccountDataService,
            PDFStoragePort pdfStoragePort,
            UserEventDataService userEventDataService,
            SubjectSubscriptionDataService subscriptionDataService,
            PdfRatingService pdfRatingService,
            PdfRatingDataService pdfRatingDataService,
            ApplicationEventPublisher eventPublisher,
            CurrentUser currentUser,
            AccessPolicy accessPolicy,
            PDFDerivatives derivatives,
            StudyPathDataService studyPathDataService) {
        this.pdfDataService = pdfDataService;
        this.subjectUnitDataService = subjectUnitDataService;
        this.subjectDataService = subjectDataService;
        this.pdfMapper = pdfMapper;
        this.userEventService = userEventService;
        this.userAccountService = userAccountService;
        this.userAccountDataService = userAccountDataService;
        this.pdfStoragePort = pdfStoragePort;
        this.userEventDataService = userEventDataService;
        this.subscriptionDataService = subscriptionDataService;
        this.pdfRatingService = pdfRatingService;
        this.pdfRatingDataService = pdfRatingDataService;
        this.eventPublisher = eventPublisher;
        this.currentUser = currentUser;
        this.accessPolicy = accessPolicy;
        this.derivatives = derivatives;
        this.studyPathDataService = studyPathDataService;
    }


    @Override
    public List<PDFDto> getPDFs(PdfSort sort, PdfKind kind) {
        logger.info("Fetching all PDFs (sort: {}, kind: {})", sort, kind);

        return sorted(toDtos(pdfDataService.getAll(kindOrNotes(kind))), sort);
    }

    @Override
    public List<PDFDto> getRecentPDFs(Integer limit, PdfKind kind) {
        logger.info("Fetching recent PDFs (limit: {}, kind: {})", limit, kind);

        return toDtos(pdfDataService.getRecent(normalizeLimit(limit), kindOrNotes(kind)));
    }

    @Override
    public List<PDFDto> getRecentPDFsForSubscriber(UserProfile user, Integer limit, PdfKind kind) throws MathtexpediaUnauthorizedException {
        logger.info("Fetching recent PDFs of subscribed subjects for user: {} (limit: {}, kind: {})", user.getId(), limit, kind);

        UserAccount account = userAccountService.getOrProvision(user);
        Set<Long> subjectIds = subscriptionDataService.getSubjectIdsByUser(account.getId());
        return toDtos(pdfDataService.getRecentBySubjects(subjectIds, normalizeLimit(limit), kindOrNotes(kind)));
    }

    @Override
    public List<PDFDto> getTopViewedPDFs(Integer limit, PdfKind kind) {
        logger.info("Fetching most viewed PDFs (limit: {}, kind: {})", limit, kind);

        return toDtosInOrder(userEventDataService.getTopViewedPdfIds(normalizeLimit(limit), kindOrNotes(kind)));
    }

    @Override
    public List<PDFDto> getTopViewedPDFsForUser(UserProfile user, Integer limit, PdfKind kind) throws MathtexpediaUnauthorizedException {
        logger.info("Fetching most viewed PDFs for user: {} (limit: {}, kind: {})", user.getId(), limit, kind);

        UserAccount account = userAccountService.getOrProvision(user);
        return toDtosInOrder(userEventDataService.getTopViewedPdfIdsByUser(account.getId(), normalizeLimit(limit), kindOrNotes(kind)));
    }

    @Override
    public List<PDFDto> getRecentlyViewedPDFsForUser(UserProfile user, Integer limit, PdfKind kind) throws MathtexpediaUnauthorizedException {
        logger.info("Fetching recently viewed PDFs for user: {} (limit: {}, kind: {})", user.getId(), limit, kind);

        UserAccount account = userAccountService.getOrProvision(user);
        Map<Long, Instant> lastViews = userEventDataService.getRecentPdfViewsByUser(account.getId(), normalizeLimit(limit), kindOrNotes(kind));

        List<PDFDto> dtos = toDtosInOrder(List.copyOf(lastViews.keySet()));
        dtos.forEach(dto -> dto.setLastViewedAt(lastViews.get(dto.getId())));
        return dtos;
    }

    @Override
    public List<PDFDto> getTopRatedPDFs(Integer limit, PdfKind kind) {
        logger.info("Fetching top rated PDFs (limit: {}, kind: {})", limit, kind);

        return toDtosInOrder(pdfRatingDataService.getTopRatedPdfIds(MIN_TOP_RATED_VOTES, normalizeLimit(limit), kindOrNotes(kind)));
    }

    @Override
    public PDFContent getPDFContent(long pdfId, UserProfile user) throws MathtexpediaNotFoundException,
            MathtexpediaUnauthorizedException, MathtexpediaPlanRequiredException {
        logger.info("Fetching content of PDF with id: {} for user: {}", pdfId, user == null ? "anonymous" : user.getId());

        PDF pdf = findByIdOrThrow(pdfId);
        accessPolicy.checkFullAccess(pdf.getAccessLevel(), user, isAuthor(pdf, user));

        PDFContent content = pdfStoragePort.download(pdf.getS3Key())
                .orElseThrow(() -> {
                    logger.error("PDF {} exists in DB but not in S3 (key {})", pdfId, pdf.getS3Key());
                    return new MathtexpediaNotFoundException("PDF content not available for id: " + pdfId);
                });

        if (user != null)
            recordViewEvent(pdf, user);
        return content;
    }

    @Override
    public PDFDto getPDF(long pdfId) throws MathtexpediaNotFoundException {
        logger.info("Fetching PDF with id: {}", pdfId);

        return toDtos(List.of(findByIdOrThrow(pdfId))).getFirst();
    }

    @Override
    public PDFPreview getPreview(long pdfId) throws MathtexpediaNotFoundException {
        String key = findByIdOrThrow(pdfId).getPreviewS3Key();
        if (key == null)
            throw new MathtexpediaNotFoundException("PDF has no preview, id: " + pdfId);

        String version = key.substring(key.lastIndexOf('/') + 1, key.lastIndexOf('.'));
        return new PDFPreview(version, () -> pdfStoragePort.download(key));
    }

    private boolean isAuthor(PDF pdf, UserProfile user) {
        return user != null && pdf.getAuthors().stream().anyMatch(a -> Objects.equals(a.getExternalId(), user.getId()));
    }

    @Override
    public List<PDFDto> getPDFsBySubjectUnit(long subjectUnitId) throws MathtexpediaNotFoundException {
        logger.info("Fetching PDFs for subject unit with id: {}", subjectUnitId);

        if (subjectUnitDataService.getById(subjectUnitId).isEmpty())
            throw new MathtexpediaNotFoundException("Subject unit not found with id: " + subjectUnitId);

        return toDtos(pdfDataService.getAllForSubjectUnit(subjectUnitId));
    }

    @Override
    public List<PDFDto> getPDFsBySubject(long subjectId, PdfSort sort, PdfKind kind) throws MathtexpediaNotFoundException {
        logger.info("Fetching PDFs for subject with id: {} (sort: {}, kind: {})", subjectId, sort, kind);

        if (subjectDataService.getById(subjectId).isEmpty())
            throw new MathtexpediaNotFoundException("Subject not found with id: " + subjectId);

        return sorted(toDtos(pdfDataService.getAllForSubject(subjectId, kindOrNotes(kind))), sort);
    }


    @Override
    public PDFDto createPDF(CreatePDFDto dto, MultipartFile file)
            throws MathtexpediaConflictException, MathtexpediaNotFoundException, MathtexpediaInvalidException {
        logger.info("Creating new PDF with name: {}", dto.getName());

        validateFile(file);
        List<String> keywords = Keywords.normalize(dto.getKeywords());

        if (pdfDataService.findByNameAndSubjectId(dto.getName(), dto.getSubjectId()).isPresent())
            throw new MathtexpediaConflictException(
                    "PDF already exists with name: " + dto.getName() + " in subject with id: " + dto.getSubjectId());

        PDF pdf = pdfMapper.toEntity(dto);
        applyKind(pdf, dto.getKind(), dto.getAcademicYear(), dto.getExamSession(), dto.getHasSolutions());
        if (keywords != null)
            pdf.setKeywords(keywords);
        pdf.setLastTimeEdited(new Date());
        resolveSubjectAndUnit(pdf, dto.getSubjectId(), dto.getSubjectUnitId());
        resolveAuthors(pdf, dto.getAuthorEmails());

        String key = newKey();
        pdf.setS3Key(key);

        byte[] content = read(file);
        upload(key, content);

        try {
            derivatives.generate(pdf, content);
            PDF created = pdfDataService.createPDF(pdf);
            eventPublisher.publishEvent(new PdfCreatedEvent(
                    created.getId(), authorIds(created), currentUser.externalIdOrNull()));
            return pdfMapper.toDto(created, 0, PdfRatingSummaryDto.empty());
        } catch (RuntimeException e) {
            safeDelete(key);
            safeDelete(pdf.getPreviewS3Key());
            if (e instanceof PersistenceException)
                throw new MathtexpediaConflictException("Error creating PDF: " + e.getMessage(), e);
            throw e;
        }
    }

    @Override
    public PDFDto updatePDF(long pdfId, UpdatePDFDto dto, MultipartFile file)
            throws MathtexpediaNotFoundException, MathtexpediaConflictException, MathtexpediaInvalidException {
        logger.info("Updating PDF with id: {} (new file: {})", pdfId, file != null && !file.isEmpty());

        PDF toUpdate = findByIdOrThrow(pdfId);

        Optional<PDF> sameName = pdfDataService.findByNameAndSubjectId(dto.getName(), dto.getSubjectId());
        if (sameName.isPresent() && !Objects.equals(sameName.get().getId(), pdfId))
            throw new MathtexpediaConflictException(
                    "PDF already exists with name: " + dto.getName() + " in subject with id: " + dto.getSubjectId());

        boolean replaceFile = file != null && !file.isEmpty();
        if (replaceFile)
            validateFile(file);
        List<String> keywords = Keywords.normalize(dto.getKeywords());

        Set<Long> previousAuthorIds = new HashSet<>(authorIds(toUpdate));

        int previousPreviewPages = toUpdate.getPreviewPages();
        String oldPreviewKey = toUpdate.getPreviewS3Key();

        pdfMapper.updateEntity(toUpdate, dto);
        applyKind(toUpdate, dto.getKind(), dto.getAcademicYear(), dto.getExamSession(), dto.getHasSolutions());
        // Nulo conserva las palabras clave actuales; una lista (también vacía) las reemplaza todas
        if (keywords != null)
            toUpdate.setKeywords(keywords);
        toUpdate.setLastTimeEdited(new Date());
        resolveSubjectAndUnit(toUpdate, dto.getSubjectId(), dto.getSubjectUnitId());
        resolveAuthors(toUpdate, dto.getAuthorEmails());

        String oldKey = toUpdate.getS3Key();
        String newKey = null;
        boolean regenerate = replaceFile || toUpdate.getPreviewPages() != previousPreviewPages;

        PDF updated;
        try {
            if (replaceFile) {
                byte[] content = read(file);
                newKey = newKey();
                upload(newKey, content);
                toUpdate.setS3Key(newKey);
                derivatives.generate(toUpdate, content);
            } else if (regenerate) {
                regenerateFromStorage(toUpdate);
            }

            updated = pdfDataService.updatePDF(toUpdate);
        } catch (RuntimeException e) {
            safeDelete(newKey);
            if (!Objects.equals(toUpdate.getPreviewS3Key(), oldPreviewKey))
                safeDelete(toUpdate.getPreviewS3Key());
            if (e instanceof PersistenceException)
                throw new MathtexpediaConflictException("Error updating PDF: " + e.getMessage(), e);
            throw e;
        }

        if (replaceFile)
            safeDelete(oldKey);
        if (regenerate)
            safeDelete(oldPreviewKey);

        // Un autor no puede tener voto en su PDF: si se añade como autor a alguien que ya lo había votado, se borra su voto
        pdfRatingDataService.deleteByUsers(pdfId, authorIds(updated));

        studyPathDataService.deleteByPdfIdOutsideSubject(pdfId, dto.getSubjectId());

        publishUpdateEvents(updated, previousAuthorIds, newKey != null);

        return toDtos(List.of(updated)).get(0);
    }

    @Override
    public void deletePDF(long pdfId) throws MathtexpediaNotFoundException {
        logger.info("Deleting PDF with id: {}", pdfId);

        PDF toDelete = findByIdOrThrow(pdfId);
        String key = toDelete.getS3Key();
        String previewKey = toDelete.getPreviewS3Key();

        pdfDataService.deletePDF(toDelete);
        safeDelete(key);
        safeDelete(previewKey);

        eventPublisher.publishEvent(new ResourceDeletedEvent(ResourceType.PDF, pdfId));
    }

    private List<Long> authorIds(PDF pdf) {
        return pdf.getAuthors().stream().map(UserAccount::getId).toList();
    }

    private void publishUpdateEvents(PDF updated, Set<Long> previousAuthorIds, boolean fileReplaced) {
        String actor = currentUser.externalIdOrNull();

        List<Long> addedAuthorIds = authorIds(updated).stream()
                .filter(id -> !previousAuthorIds.contains(id))
                .toList();
        if (!addedAuthorIds.isEmpty())
            eventPublisher.publishEvent(new PdfAuthorsAddedEvent(updated.getId(), addedAuthorIds, actor));

        // Solo el reemplazo del fichero se notifica: cambiar nombre o descripción no es una novedad para el lector
        if (fileReplaced)
            eventPublisher.publishEvent(new PdfFileReplacedEvent(updated.getId(), actor));
    }

    /** Sin tipo, apuntes: los listados existentes no deben mezclar exámenes hasta que el cliente los pida. */
    private PdfKind kindOrNotes(PdfKind kind) {
        return kind == null ? PdfKind.NOTES : kind;
    }

    /**
     * Aplica tipo y datos de examen. Los campos nulos no cambian nada; las cadenas en blanco borran el valor. Curso,
     * convocatoria y 'hasSolutions' solo existen en un EXAM: con otro tipo resultante se rechazan si traen valor y,
     * si el PDF deja de ser un examen, se borran.
     */
    private void applyKind(PDF pdf, PdfKind kind, String academicYear, String examSession, Boolean hasSolutions)
            throws MathtexpediaInvalidException {
        if (kind != null)
            pdf.setKind(kind);

        String year = academicYear == null ? null : academicYear.strip();
        String session = examSession == null ? null : examSession.strip();

        if (pdf.getKind() != PdfKind.EXAM) {
            if ((year != null && !year.isEmpty()) || (session != null && !session.isEmpty()) || Boolean.TRUE.equals(hasSolutions))
                throw new MathtexpediaInvalidException(
                        "academicYear, examSession and hasSolutions are only allowed when kind is EXAM");
            pdf.setAcademicYear(null);
            pdf.setExamSession(null);
            pdf.setHasSolutions(false);
            return;
        }

        if (year != null) {
            if (!year.isEmpty() && !isConsecutiveYears(year))
                throw new MathtexpediaInvalidException("academicYear must be two consecutive years, e.g. 2024-2025");
            pdf.setAcademicYear(year.isEmpty() ? null : year);
        }
        if (session != null)
            pdf.setExamSession(session.isEmpty() ? null : session);
        if (hasSolutions != null)
            pdf.setHasSolutions(hasSolutions);
    }

    private boolean isConsecutiveYears(String year) {
        String[] parts = year.split("-");
        return parts.length == 2 && Integer.parseInt(parts[1]) == Integer.parseInt(parts[0]) + 1;
    }

    private int normalizeLimit(Integer limit) {
        if (limit == null)
            return DEFAULT_FEED_LIMIT;
        return Math.max(1, Math.min(limit, MAX_FEED_LIMIT));
    }

    private List<PDFDto> toDtos(List<PDF> pdfs) {
        List<Long> ids = pdfs.stream().map(PDF::getId).toList();
        Map<Long, Long> views = userEventDataService.countPdfViews(ids);
        Map<Long, PdfRatingSummaryDto> ratings = pdfRatingService.getSummaries(ids);
        return pdfs.stream()
                .map(pdf -> pdfMapper.toDto(pdf, views.getOrDefault(pdf.getId(), 0L), ratings.get(pdf.getId())))
                .toList();
    }

    /** Ordena los DTOs según el criterio; con {@code sort} nulo los devuelve tal cual. */
    private List<PDFDto> sorted(List<PDFDto> dtos, PdfSort sort) {
        if (sort == null)
            return dtos;

        return dtos.stream().sorted(comparatorFor(sort)).toList();
    }

    private Comparator<PDFDto> comparatorFor(PdfSort sort) {
        Comparator<PDFDto> byIdDesc = Comparator.comparing(PDFDto::getId, Comparator.reverseOrder());

        return switch (sort) {
            case RATING -> Comparator
                    .comparingDouble((PDFDto dto) -> dto.getRating().getScore()).reversed()
                    .thenComparing(Comparator.comparingLong((PDFDto dto) -> dto.getRating().getLikeCount()).reversed())
                    .thenComparing(Comparator.comparingLong(PDFDto::getViewCount).reversed())
                    .thenComparing(byIdDesc);
            case VIEWS -> Comparator.comparingLong(PDFDto::getViewCount).reversed().thenComparing(byIdDesc);
            case RECENT -> Comparator
                    .comparing(PDFDto::getLastTimeEdited, Comparator.nullsLast(Comparator.<Date>reverseOrder()))
                    .thenComparing(byIdDesc);
            case NAME -> {
                // PRIMARY ignora mayúsculas y acentos
                Collator collator = Collator.getInstance(Locale.forLanguageTag("es"));
                collator.setStrength(Collator.PRIMARY);
                yield Comparator.comparing(PDFDto::getName, Comparator.nullsLast(collator))
                        .thenComparing(PDFDto::getId);
            }
        };
    }

    private List<PDFDto> toDtosInOrder(List<Long> orderedIds) {
        Map<Long, PDF> byId = new HashMap<>();
        pdfDataService.getByIds(orderedIds).forEach(pdf -> byId.put(pdf.getId(), pdf));

        return toDtos(orderedIds.stream().map(byId::get).filter(Objects::nonNull).toList());
    }

    private PDF findByIdOrThrow(long pdfId) throws MathtexpediaNotFoundException {
        return pdfDataService.getPDFById(pdfId)
                .orElseThrow(() -> new MathtexpediaNotFoundException("PDF not found with id: " + pdfId));
    }

    private void recordViewEvent(PDF pdf, UserProfile user) {
        try {
            Map<String, Object> eventData = new HashMap<>();
            eventData.put("pdfId", pdf.getId());
            userEventService.record(userAccountService.getOrProvision(user), EventType.PDF_VIEWED, eventData);
        } catch (MathtexpediaUnauthorizedException e) {
            logger.warn("User {} is not authorized to view PDF {}", user.getId(), pdf.getId());
        }
    }

    private void resolveSubjectAndUnit(PDF target, Long subjectId, Long subjectUnitId)
            throws MathtexpediaNotFoundException, MathtexpediaInvalidException {

        Subject subject = subjectDataService.getById(subjectId)
                .orElseThrow(() -> new MathtexpediaNotFoundException("Subject not found with id: " + subjectId));
        target.setSubject(subject);

        if (subjectUnitId != null) {
            SubjectUnit subjectUnit = subjectUnitDataService.getById(subjectUnitId)
                    .orElseThrow(() -> new MathtexpediaNotFoundException("Subject unit not found with id: " + subjectUnitId));

            if (!Objects.equals(subjectUnit.getSubject().getId(), subjectId))
                throw new MathtexpediaInvalidException("Subject unit with id: " + subjectUnitId + " does not belong to subject with id: " + subjectId);

            target.setSubjectUnit(subjectUnit);
        } else {
            target.setSubjectUnit(null);
        }
    }

    private void resolveAuthors(PDF target, List<String> authorEmails)
            throws MathtexpediaNotFoundException, MathtexpediaInvalidException {

        if (authorEmails == null || authorEmails.isEmpty())
            throw new MathtexpediaInvalidException("PDF must have at least one author");

        List<String> emails = authorEmails.stream()
                .map(email -> email.trim().toLowerCase())
                .toList();

        if (new HashSet<>(emails).size() != emails.size())
            throw new MathtexpediaInvalidException("Author list contains duplicated users");

        Map<String, UserAccount> usersByEmail = new HashMap<>();
        for (UserAccount user : userAccountDataService.getByEmails(emails)) {
            if (usersByEmail.put(user.getEmail().toLowerCase(), user) != null)
                throw new MathtexpediaInvalidException("More than one user found with email: " + user.getEmail());
        }

        List<UserAccount> authors = new ArrayList<>(emails.size());
        for (String email : emails) {
            UserAccount author = usersByEmail.get(email);
            if (author == null)
                throw new MathtexpediaNotFoundException("User not found with email: " + email);
            authors.add(author);
        }

        target.getAuthors().clear();
        target.getAuthors().addAll(authors);
    }

    /** Clave opaca: renombrar o mover de tema no obliga a mover el objeto en S3. */
    private String newKey() {
        return KEY_PREFIX + UUID.randomUUID() + ".pdf";
    }

    private void validateFile(MultipartFile file) throws MathtexpediaInvalidException {
        if (file == null || file.isEmpty())
            throw new MathtexpediaInvalidException("PDF file is required");

        if (file.getContentType() != null && !PDF_CONTENT_TYPE.equalsIgnoreCase(file.getContentType()))
            throw new MathtexpediaInvalidException("File must be of type application/pdf");

        // El Content-Type lo pone el cliente; se comprueba también la cabecera real del fichero.
        try (InputStream in = file.getInputStream()) {
            if (!Arrays.equals(in.readNBytes(PDF_MAGIC.length), PDF_MAGIC))
                throw new MathtexpediaInvalidException("File is not a valid PDF");
        } catch (IOException e) {
            throw new MathtexpediaInvalidException("Uploaded file could not be read");
        }
    }

    private byte[] read(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Error reading uploaded file", e);
        }
    }

    private void upload(String key, byte[] content) {
        pdfStoragePort.upload(key, new ByteArrayInputStream(content), content.length);
    }

    private void regenerateFromStorage(PDF pdf) {
        PDFContent stored = pdfStoragePort.download(pdf.getS3Key()).orElse(null);
        if (stored == null) {
            logger.warn("PDF {} exists in DB but not in S3 (key {})", pdf.getId(), pdf.getS3Key());
            derivatives.clear(pdf);
            return;
        }

        try (InputStream in = stored.stream()) {
            derivatives.generate(pdf, in.readAllBytes());
        } catch (IOException e) {
            throw new UncheckedIOException("Error reading stored PDF", e);
        }
    }

    private void safeDelete(String key) {
        if (key == null)
            return;

        try {
            pdfStoragePort.delete(key);
        } catch (RuntimeException e) {
            logger.warn("Could not delete S3 object {} (orphan left in bucket)", key, e);
        }
    }
}
