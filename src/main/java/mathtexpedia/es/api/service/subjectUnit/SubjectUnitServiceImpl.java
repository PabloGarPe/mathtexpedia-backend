package mathtexpedia.es.api.service.subjectUnit;

import jakarta.persistence.PersistenceException;
import mathtexpedia.es.api.domain.exception.MathtexpediaConflictException;
import mathtexpedia.es.api.domain.event.ResourceDeletedEvent;
import mathtexpedia.es.api.domain.event.SubjectUnitCreatedEvent;
import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidFieldException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.model.notification.ResourceType;
import mathtexpedia.es.api.domain.model.subjectUnit.CreateSubjectUnitDto;
import mathtexpedia.es.api.domain.model.subjectUnit.SetSubjectUnitToolsDto;
import mathtexpedia.es.api.domain.model.subjectUnit.SubjectUnitDetailDto;
import mathtexpedia.es.api.domain.model.tool.ToolUnitDto;
import mathtexpedia.es.api.domain.model.subjectUnit.UpdateSubjectUnitDto;
import mathtexpedia.es.api.infrastructure.security.CurrentUser;
import mathtexpedia.es.api.persistence.pdf.PDFDataService;
import mathtexpedia.es.api.persistence.cheatSheet.CheatSheetDataService;
import mathtexpedia.es.api.persistence.quiz.QuizDataService;
import mathtexpedia.es.api.persistence.subject.Subject;
import mathtexpedia.es.api.persistence.subject.SubjectDataService;
import mathtexpedia.es.api.persistence.subjectUnit.SubjectUnit;
import mathtexpedia.es.api.persistence.subjectUnit.SubjectUnitDataService;
import mathtexpedia.es.api.persistence.subjectUnitTool.SubjectUnitToolDataService;
import org.slf4j.Logger;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class SubjectUnitServiceImpl implements SubjectUnitService {

    private static final Logger logger = org.slf4j.LoggerFactory.getLogger(SubjectUnitServiceImpl.class);

    private static final int MAX_TOOLS_PER_UNIT = 30;
    private static final int MAX_TOOL_SLUG_LENGTH = 80;
    private static final Pattern TOOL_SLUG_FORMAT = Pattern.compile("[a-z0-9-]+");
    private static final String TOOL_SLUGS_FIELD = "toolSlugs";

    private final SubjectUnitDataService subjectUnitDataService;
    private final SubjectUnitToolDataService subjectUnitToolDataService;
    private final SubjectDataService subjectDataService;
    private final PDFDataService pDFDataService;
    private final QuizDataService quizDataService;
    private final CheatSheetDataService cheatSheetDataService;
    private final SubjectUnitMapper subjectUnitMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final CurrentUser currentUser;

    public SubjectUnitServiceImpl(
            SubjectUnitDataService subjectUnitService,
            SubjectUnitToolDataService subjectUnitToolDataService,
            SubjectDataService subjectService,
            PDFDataService pDFDataService,
            QuizDataService quizDataService,
            CheatSheetDataService cheatSheetDataService,
            SubjectUnitMapper subjectUnitMapper,
            ApplicationEventPublisher eventPublisher,
            CurrentUser currentUser
    ) {
        this.subjectUnitDataService = subjectUnitService;
        this.subjectUnitToolDataService = subjectUnitToolDataService;
        this.subjectDataService = subjectService;
        this.pDFDataService = pDFDataService;
        this.quizDataService = quizDataService;
        this.cheatSheetDataService = cheatSheetDataService;
        this.subjectUnitMapper = subjectUnitMapper;
        this.eventPublisher = eventPublisher;
        this.currentUser = currentUser;
    }

    @Override
    public List<SubjectUnitDetailDto> getSubjectsUnitsBySubjectId(long subjectId) throws MathtexpediaNotFoundException {
        logger.info("Getting subject units for subject with id: {}", subjectId);

        if (subjectDataService.getById(subjectId).isEmpty()) {
            throw new MathtexpediaNotFoundException("Subject not found with id: " + subjectId);
        }

        List<SubjectUnit> units = subjectUnitDataService.getAllForSubject(subjectId);
        Map<Long, List<String>> toolsByUnit = subjectUnitToolDataService.getSlugsByUnitIds(units.stream().map(SubjectUnit::getId).toList());
        return units.stream()
                .map(unit -> subjectUnitMapper.toDetailDto(unit, toolsByUnit.getOrDefault(unit.getId(), List.of())))
                .toList();
    }

    @Override
    public Optional<SubjectUnitDetailDto> getSubjectUnit(long id) {
        logger.info("Getting subject unit with id: {}", id);

        return subjectUnitDataService.getById(id).map(this::toDetailDto);
    }

    @Override
    public SubjectUnitDetailDto create(CreateSubjectUnitDto dto, long subjectId) throws MathtexpediaNotFoundException, MathtexpediaConflictException {
        logger.info("Creating subject unit: {}", dto);

        SubjectUnit subjectUnit = subjectUnitMapper.toEntity(dto);

        Optional<Subject> subject = subjectDataService.getById(subjectId);
        if (subject.isEmpty()) {
            throw new MathtexpediaNotFoundException("Subject not found with id: " + subjectId);
        }

        subjectUnit.setSubject(subject.get());
        try {
            SubjectUnit created = subjectUnitDataService.create(subjectUnit);
            eventPublisher.publishEvent(new SubjectUnitCreatedEvent(created.getId(), subjectId, currentUser.externalIdOrNull()));
            return subjectUnitMapper.toDetailDto(created, List.of());
        } catch (PersistenceException e) {
            throw new MathtexpediaConflictException("Error creating subject unit: " + e.getMessage(), e);
        }
    }

    @Override
    public void delete(long id) throws MathtexpediaNotFoundException, MathtexpediaConflictException {
        logger.info("Deleting subject unit with id: {}", id);

        SubjectUnit toDelete = subjectUnitDataService.getById(id)
                .orElseThrow(() -> new MathtexpediaNotFoundException("Subject unit not found with id: " + id));

        if(!pDFDataService.getAllForSubjectUnit(id).isEmpty())
            throw new MathtexpediaConflictException("Cannot delete subject unit with id: " + id + " because it has associated PDFs.");

        if (!quizDataService.getAllBySubjectUnitId(id, false).isEmpty())
            throw new MathtexpediaConflictException("Cannot delete subject unit with id: " + id + " because it has associated quizzes.");

        if (cheatSheetDataService.existsBySubjectUnitId(id))
            throw new MathtexpediaConflictException("Cannot delete subject unit with id: " + id + " because it has associated cheat sheets.");

        subjectUnitDataService.delete(toDelete);
        eventPublisher.publishEvent(new ResourceDeletedEvent(ResourceType.SUBJECT_UNIT, id));
    }

    @Override
    public SubjectUnitDetailDto update(long id, UpdateSubjectUnitDto dto) throws MathtexpediaNotFoundException, MathtexpediaConflictException {
        logger.info("Updating subject unit with id: {}", id);

        SubjectUnit toUpdate = subjectUnitDataService.getById(id)
                .orElseThrow(() -> new MathtexpediaNotFoundException("Subject unit not found with id: " + id));

        subjectUnitMapper.updateEntity(toUpdate, dto);
        try {
            SubjectUnit updated = subjectUnitDataService.update(toUpdate);
            return toDetailDto(updated);
        } catch (PersistenceException e) {
            throw new MathtexpediaConflictException("Error updating subject unit: " + e.getMessage(), e);
        }
    }

    @Override
    public SubjectUnitDetailDto setTools(long id, SetSubjectUnitToolsDto dto) throws MathtexpediaNotFoundException, MathtexpediaInvalidException {
        logger.info("Setting tools of subject unit with id: {}", id);

        SubjectUnit unit = subjectUnitDataService.getById(id)
                .orElseThrow(() -> new MathtexpediaNotFoundException("Subject unit not found with id: " + id));
        validateToolSlugs(dto.getToolSlugs());

        subjectUnitToolDataService.replaceForUnit(id, dto.getToolSlugs());
        return subjectUnitMapper.toDetailDto(unit, List.copyOf(dto.getToolSlugs()));
    }

    @Override
    public List<ToolUnitDto> getUnitsByTool(String toolSlug) {
        logger.info("Getting subject units of tool: {}", toolSlug);

        return subjectUnitToolDataService.getUnitsBySlug(toolSlug);
    }

    private SubjectUnitDetailDto toDetailDto(SubjectUnit unit) {
        return subjectUnitMapper.toDetailDto(unit, subjectUnitToolDataService.getSlugsByUnitIds(List.of(unit.getId()))
                .getOrDefault(unit.getId(), List.of()));
    }

    /** No se valida contra una lista de herramientas (el backend no las conoce): solo formato, repetidos y cantidad. */
    private void validateToolSlugs(List<String> toolSlugs) throws MathtexpediaInvalidFieldException {
        if (toolSlugs == null)
            throw new MathtexpediaInvalidFieldException(TOOL_SLUGS_FIELD, "is required (send an empty list to remove all tools)");
        if (toolSlugs.size() > MAX_TOOLS_PER_UNIT)
            throw new MathtexpediaInvalidFieldException(TOOL_SLUGS_FIELD, "must have at most " + MAX_TOOLS_PER_UNIT + " tools");

        Set<String> seen = new HashSet<>();
        for (int i = 0; i < toolSlugs.size(); i++) {
            String field = TOOL_SLUGS_FIELD + "[" + i + "]";
            String slug = toolSlugs.get(i);

            if (slug == null || slug.isEmpty())
                throw new MathtexpediaInvalidFieldException(field, "must not be empty");
            if (slug.length() > MAX_TOOL_SLUG_LENGTH)
                throw new MathtexpediaInvalidFieldException(field, "must have at most " + MAX_TOOL_SLUG_LENGTH + " characters");
            if (!TOOL_SLUG_FORMAT.matcher(slug).matches())
                throw new MathtexpediaInvalidFieldException(field, "must contain only lowercase letters, digits and hyphens");
            if (!seen.add(slug))
                throw new MathtexpediaInvalidFieldException(field, "is repeated: " + slug);
        }
    }
}
