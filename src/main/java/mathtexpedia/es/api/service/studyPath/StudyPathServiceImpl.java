package mathtexpedia.es.api.service.studyPath;

import mathtexpedia.es.api.domain.exception.MathtexpediaFieldInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.studyPath.*;
import mathtexpedia.es.api.domain.security.UserProfile;
import mathtexpedia.es.api.persistence.pdf.PDF;
import mathtexpedia.es.api.persistence.pdf.PDFDataService;
import mathtexpedia.es.api.persistence.quiz.Quiz;
import mathtexpedia.es.api.persistence.quiz.QuizDataService;
import mathtexpedia.es.api.persistence.quizAttempt.QuizAttemptDataService;
import mathtexpedia.es.api.persistence.studyPath.StudyPathDataService;
import mathtexpedia.es.api.persistence.studyPath.StudyPathStep;
import mathtexpedia.es.api.persistence.studyPath.StudyPathStepRow;
import mathtexpedia.es.api.persistence.subject.SubjectDataService;
import mathtexpedia.es.api.persistence.subjectUnit.SubjectUnit;
import mathtexpedia.es.api.persistence.subjectUnit.SubjectUnitDataService;
import mathtexpedia.es.api.persistence.user.UserAccount;
import mathtexpedia.es.api.persistence.userEvent.UserEventDataService;
import mathtexpedia.es.api.service.userAccount.UserAccountService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class StudyPathServiceImpl implements StudyPathService {

    private static final Logger logger = LoggerFactory.getLogger(StudyPathServiceImpl.class);

    private static final int MAX_UNIT_STEPS = 30;
    private static final int MAX_CLOSING_STEPS = 15;
    private static final int MAX_NOTE_LENGTH = 140;
    private static final int MAX_TOOL_SLUG_LENGTH = 80;
    private static final int MAX_SUMMARY_SUBJECTS = 100;
    private static final Pattern TOOL_SLUG = Pattern.compile("[a-z0-9-]+");

    private final StudyPathDataService studyPathDataService;
    private final SubjectDataService subjectDataService;
    private final SubjectUnitDataService subjectUnitDataService;
    private final PDFDataService pdfDataService;
    private final QuizDataService quizDataService;
    private final QuizAttemptDataService quizAttemptDataService;
    private final UserEventDataService userEventDataService;
    private final UserAccountService userAccountService;

    public StudyPathServiceImpl(
            StudyPathDataService studyPathDataService,
            SubjectDataService subjectDataService,
            SubjectUnitDataService subjectUnitDataService,
            PDFDataService pdfDataService,
            QuizDataService quizDataService,
            QuizAttemptDataService quizAttemptDataService,
            UserEventDataService userEventDataService,
            UserAccountService userAccountService) {
        this.studyPathDataService = studyPathDataService;
        this.subjectDataService = subjectDataService;
        this.subjectUnitDataService = subjectUnitDataService;
        this.pdfDataService = pdfDataService;
        this.quizDataService = quizDataService;
        this.quizAttemptDataService = quizAttemptDataService;
        this.userEventDataService = userEventDataService;
        this.userAccountService = userAccountService;
    }

    @Override
    public StudyPathDto getStudyPath(long subjectId, boolean includeHidden) throws MathtexpediaNotFoundException {
        logger.info("Fetching study path of subject {} (includeHidden: {})", subjectId, includeHidden);

        checkSubjectExists(subjectId);

        Map<Long, List<StudyPathStepDto>> units = new LinkedHashMap<>();
        List<StudyPathStepDto> closing = new ArrayList<>();

        for (StudyPathStepRow row : studyPathDataService.getBySubjectIds(List.of(subjectId))) {
            if (!includeHidden && row.isHidden())
                continue;

            List<StudyPathStepDto> target = row.subjectUnitId() == null
                    ? closing
                    : units.computeIfAbsent(row.subjectUnitId(), id -> new ArrayList<>());
            target.add(toDto(row));
        }

        List<StudyPathUnitDto> unitDtos = units.entrySet().stream()
                .map(unit -> new StudyPathUnitDto(unit.getKey(), unit.getValue()))
                .toList();

        return new StudyPathDto(subjectId, unitDtos, closing);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudyPathStepsDto replaceUnitPath(long subjectUnitId, SaveStudyPathDto dto)
            throws MathtexpediaNotFoundException, MathtexpediaInvalidException {
        logger.info("Replacing study path of subject unit {}", subjectUnitId);

        SubjectUnit unit = subjectUnitDataService.getById(subjectUnitId)
                .orElseThrow(() -> new MathtexpediaNotFoundException("Subject unit not found with id: " + subjectUnitId));

        return replace(unit.getSubject().getId(), subjectUnitId, dto, MAX_UNIT_STEPS);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StudyPathStepsDto replaceClosingPath(long subjectId, SaveStudyPathDto dto)
            throws MathtexpediaNotFoundException, MathtexpediaInvalidException {
        logger.info("Replacing closing study path of subject {}", subjectId);

        checkSubjectExists(subjectId);

        return replace(subjectId, null, dto, MAX_CLOSING_STEPS);
    }

    @Override
    public StudyPathProgressDto getProgress(long subjectId, UserProfile user)
            throws MathtexpediaNotFoundException, MathtexpediaUnauthorizedException {
        logger.info("Fetching study path progress of subject {} for user {}", subjectId, user.getId());

        checkSubjectExists(subjectId);
        UserAccount account = userAccountService.getOrProvision(user);

        return calculateProgress(account.getId(), studyPathDataService.getBySubjectIds(List.of(subjectId)))
                .getOrDefault(subjectId, new StudyPathProgressDto(0, 0, null, List.of(), List.of()));
    }

    @Override
    public List<StudyPathSummaryDto> getSummaries(List<Long> subjectIds, UserProfile user)
            throws MathtexpediaInvalidException, MathtexpediaUnauthorizedException {
        logger.info("Fetching study path summaries for user {}", user.getId());

        Set<Long> ids = new LinkedHashSet<>(subjectIds);
        if (ids.size() > MAX_SUMMARY_SUBJECTS)
            throw new MathtexpediaFieldInvalidException("subjectIds", "Como máximo " + MAX_SUMMARY_SUBJECTS + " asignaturas");

        UserAccount account = userAccountService.getOrProvision(user);
        // Una ruta que solo tiene cuestionarios ocultos no existe para el alumno
        List<StudyPathStepRow> steps = studyPathDataService.getBySubjectIds(ids).stream()
                .filter(step -> !step.isHidden())
                .toList();
        Map<Long, StudyPathProgressDto> progress = calculateProgress(account.getId(), steps);

        return ids.stream()
                .filter(progress::containsKey)
                .map(id -> {
                    StudyPathProgressDto subject = progress.get(id);
                    return new StudyPathSummaryDto(id, subject.done(), subject.total(), subject.next());
                })
                .toList();
    }

    /** Progreso por asignatura, con una sola consulta de vistas y otra de intentos para todas. */
    private Map<Long, StudyPathProgressDto> calculateProgress(long userId, List<StudyPathStepRow> steps) {
        Set<Long> pdfIds = steps.stream().map(StudyPathStepRow::pdfId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> quizIds = steps.stream().map(StudyPathStepRow::quizId).filter(Objects::nonNull).collect(Collectors.toSet());

        Map<Long, Instant> pdfViews = userEventDataService.getLastPdfViews(userId, pdfIds);
        Map<Long, StudyPathProgressCalculator.QuizActivity> quizzes = quizAttemptDataService.getBestScores(userId, quizIds)
                .stream()
                .collect(Collectors.toMap(
                        best -> best.quizId(),
                        best -> new StudyPathProgressCalculator.QuizActivity(best.bestScore(), best.lastAttemptAt())));

        Map<Long, List<StudyPathStepRow>> bySubject = steps.stream()
                .collect(Collectors.groupingBy(StudyPathStepRow::subjectId, LinkedHashMap::new, Collectors.toList()));

        Map<Long, StudyPathProgressDto> progress = new HashMap<>();
        bySubject.forEach((subjectId, subjectSteps) ->
                progress.put(subjectId, StudyPathProgressCalculator.calculate(subjectSteps, pdfViews, quizzes)));
        return progress;
    }

    private StudyPathStepsDto replace(long subjectId, Long subjectUnitId, SaveStudyPathDto dto, int maxSteps)
            throws MathtexpediaInvalidException {
        List<SaveStudyPathStepDto> requested = dto.getSteps();
        if (requested == null)
            throw new MathtexpediaFieldInvalidException("steps", "Es obligatorio; una lista vacía quita la ruta");
        if (requested.size() > maxSteps)
            throw new MathtexpediaFieldInvalidException("steps", "Como máximo " + maxSteps + " pasos");

        List<StudyPathStep> steps = new ArrayList<>(requested.size());
        Set<String> contents = new HashSet<>();

        for (int i = 0; i < requested.size(); i++) {
            String path = "steps[" + i + "]";
            StudyPathStep step = toEntity(requested.get(i), path, subjectId);
            step.setPosition(i);

            StudyStepKind kind = StudyStepKind.valueOf(step.getKind());
            Object content = switch (kind) {
                case PDF -> step.getPdf().getId();
                case QUIZ -> step.getQuiz().getId();
                case TOOL -> step.getToolSlug();
            };
            if (!contents.add(kind + ":" + content))
                throw new MathtexpediaFieldInvalidException(path + "." + contentField(kind), "Este contenido ya está en la ruta");

            steps.add(step);
        }

        studyPathDataService.replace(subjectId, subjectUnitId, steps);

        return new StudyPathStepsDto(steps.stream().map(StudyPathServiceImpl::toDto).toList());
    }

    private StudyPathStep toEntity(SaveStudyPathStepDto dto, String path, long subjectId) throws MathtexpediaInvalidException {
        if (dto == null)
            throw new MathtexpediaFieldInvalidException(path, "El paso no puede ser nulo");

        StudyStepKind kind = parseKind(dto.getKind(), path);
        checkOnlyContentOfKind(dto, kind, path);

        if (dto.getMinScore() != null) {
            if (kind != StudyStepKind.QUIZ)
                throw new MathtexpediaFieldInvalidException(path + ".minScore", "Solo se admite en cuestionarios");
            double score = dto.getMinScore();
            if (score < 0 || score > 10 || score * 2 != Math.rint(score * 2))
                throw new MathtexpediaFieldInvalidException(path + ".minScore", "Debe estar entre 0 y 10, en pasos de 0,5");
        }

        String note = dto.getNote() == null || dto.getNote().isBlank() ? null : dto.getNote().strip();
        if (note != null && note.codePointCount(0, note.length()) > MAX_NOTE_LENGTH)
            throw new MathtexpediaFieldInvalidException(path + ".note", "Como máximo " + MAX_NOTE_LENGTH + " caracteres");

        StudyPathStep step = new StudyPathStep();
        step.setKind(kind.name());
        step.setNote(note);
        step.setOptional(Boolean.TRUE.equals(dto.getOptional()));
        step.setMinScore(dto.getMinScore());

        switch (kind) {
            case PDF -> step.setPdf(findPdf(dto.getPdfId(), subjectId, path));
            case QUIZ -> step.setQuiz(findQuiz(dto.getQuizId(), subjectId, path));
            case TOOL -> {
                if (dto.getToolSlug().length() > MAX_TOOL_SLUG_LENGTH || !TOOL_SLUG.matcher(dto.getToolSlug()).matches())
                    throw new MathtexpediaFieldInvalidException(path + ".toolSlug",
                            "Como máximo " + MAX_TOOL_SLUG_LENGTH + " caracteres: a-z, 0-9 y guiones");
                step.setToolSlug(dto.getToolSlug());
            }
        }

        return step;
    }

    private static StudyStepKind parseKind(String kind, String path) throws MathtexpediaFieldInvalidException {
        return Arrays.stream(StudyStepKind.values())
                .filter(value -> value.name().equals(kind))
                .findFirst()
                .orElseThrow(() -> new MathtexpediaFieldInvalidException(path + ".kind", "Debe ser PDF, QUIZ o TOOL"));
    }

    /** Exactamente el campo que corresponde al tipo: ni falta ni sobra otro. */
    private static void checkOnlyContentOfKind(SaveStudyPathStepDto dto, StudyStepKind kind, String path)
            throws MathtexpediaFieldInvalidException {
        Map<StudyStepKind, Object> contents = new EnumMap<>(StudyStepKind.class);
        contents.put(StudyStepKind.PDF, dto.getPdfId());
        contents.put(StudyStepKind.QUIZ, dto.getQuizId());
        contents.put(StudyStepKind.TOOL, dto.getToolSlug());

        if (contents.get(kind) == null)
            throw new MathtexpediaFieldInvalidException(path + "." + contentField(kind), "Es obligatorio en un paso " + kind);

        for (Map.Entry<StudyStepKind, Object> content : contents.entrySet()) {
            if (content.getKey() != kind && content.getValue() != null)
                throw new MathtexpediaFieldInvalidException(path + "." + contentField(content.getKey()),
                        "No se admite en un paso " + kind);
        }
    }

    private static String contentField(StudyStepKind kind) {
        return switch (kind) {
            case PDF -> "pdfId";
            case QUIZ -> "quizId";
            case TOOL -> "toolSlug";
        };
    }

    private PDF findPdf(long pdfId, long subjectId, String path) throws MathtexpediaFieldInvalidException {
        return pdfDataService.getPDFById(pdfId)
                .filter(pdf -> Objects.equals(pdf.getSubject().getId(), subjectId))
                .orElseThrow(() -> new MathtexpediaFieldInvalidException(path + ".pdfId",
                        "No existe ningún PDF con id " + pdfId + " en la asignatura"));
    }

    private Quiz findQuiz(long quizId, long subjectId, String path) throws MathtexpediaFieldInvalidException {
        return quizDataService.getById(quizId)
                .filter(quiz -> Objects.equals(quiz.getSubject().getId(), subjectId))
                .orElseThrow(() -> new MathtexpediaFieldInvalidException(path + ".quizId",
                        "No existe ningún cuestionario con id " + quizId + " en la asignatura"));
    }

    private void checkSubjectExists(long subjectId) throws MathtexpediaNotFoundException {
        if (subjectDataService.getById(subjectId).isEmpty())
            throw new MathtexpediaNotFoundException("Subject not found with id: " + subjectId);
    }

    private static StudyPathStepDto toDto(StudyPathStepRow row) {
        return new StudyPathStepDto(row.id(), StudyStepKind.valueOf(row.kind()), row.pdfId(), row.quizId(),
                row.toolSlug(), row.note(), row.optional(), row.minScore());
    }

    private static StudyPathStepDto toDto(StudyPathStep step) {
        return new StudyPathStepDto(step.getId(), StudyStepKind.valueOf(step.getKind()),
                step.getPdf() == null ? null : step.getPdf().getId(),
                step.getQuiz() == null ? null : step.getQuiz().getId(),
                step.getToolSlug(), step.getNote(), step.isOptional(), step.getMinScore());
    }
}
