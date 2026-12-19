package mathtexpedia.es.api.service.cheatSheet;

import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidFieldException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaPlanRequiredException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.access.AccessLevel;
import mathtexpedia.es.api.domain.model.cheatSheet.CheatSheetBlock;
import mathtexpedia.es.api.domain.model.cheatSheet.CheatSheetBlockType;
import mathtexpedia.es.api.domain.model.cheatSheet.CheatSheetDto;
import mathtexpedia.es.api.domain.model.cheatSheet.CheatSheetSection;
import mathtexpedia.es.api.domain.model.cheatSheet.ImportCheatSheetDto;
import mathtexpedia.es.api.domain.model.cheatSheet.UpdateCheatSheetDto;
import mathtexpedia.es.api.domain.model.userEvent.EventType;
import mathtexpedia.es.api.domain.security.UserProfile;
import mathtexpedia.es.api.domain.security.UserRole;
import mathtexpedia.es.api.persistence.cheatSheet.CheatSheet;
import mathtexpedia.es.api.persistence.cheatSheet.CheatSheetDataService;
import mathtexpedia.es.api.persistence.studyPath.StudyPathDataService;
import mathtexpedia.es.api.persistence.subject.Subject;
import mathtexpedia.es.api.persistence.subject.SubjectDataService;
import mathtexpedia.es.api.persistence.subjectUnit.SubjectUnit;
import mathtexpedia.es.api.persistence.subjectUnit.SubjectUnitDataService;
import mathtexpedia.es.api.service.access.AccessPolicy;
import mathtexpedia.es.api.service.userAccount.UserAccountService;
import mathtexpedia.es.api.service.userEvent.UserEventService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class CheatSheetServiceImpl implements CheatSheetService {

    static final int MAX_SECTIONS = 20;
    static final int MAX_BLOCKS_PER_SECTION = 30;
    static final int MAX_BLOCK_CONTENT = 2000;
    static final int MAX_TITLE = 120;
    static final int MAX_DESCRIPTION = 500;

    private static final String NOT_FOUND_MESSAGE = "Cheat sheet not found with id: ";

    private final Logger logger = LoggerFactory.getLogger(getClass());

    private final CheatSheetDataService cheatSheetDataService;
    private final SubjectDataService subjectDataService;
    private final SubjectUnitDataService subjectUnitDataService;
    private final CheatSheetMapper cheatSheetMapper;
    private final AccessPolicy accessPolicy;
    private final UserEventService userEventService;
    private final UserAccountService userAccountService;
    private final StudyPathDataService studyPathDataService;

    public CheatSheetServiceImpl(CheatSheetDataService cheatSheetDataService, SubjectDataService subjectDataService,
                                 SubjectUnitDataService subjectUnitDataService, CheatSheetMapper cheatSheetMapper,
                                 AccessPolicy accessPolicy, UserEventService userEventService,
                                 UserAccountService userAccountService, StudyPathDataService studyPathDataService) {
        this.cheatSheetDataService = cheatSheetDataService;
        this.subjectDataService = subjectDataService;
        this.subjectUnitDataService = subjectUnitDataService;
        this.cheatSheetMapper = cheatSheetMapper;
        this.accessPolicy = accessPolicy;
        this.userEventService = userEventService;
        this.userAccountService = userAccountService;
        this.studyPathDataService = studyPathDataService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CheatSheetDto> getPublicList(Long subjectId, Long subjectUnitId) {
        logger.info("Fetching visible cheat sheets (subject {}, unit {})", subjectId, subjectUnitId);

        return cheatSheetDataService.getAll(subjectId, subjectUnitId, true).stream().map(cheatSheetMapper::toListDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CheatSheetDto> getAllForAdmin(Long subjectId, Long subjectUnitId) {
        logger.info("Fetching all cheat sheets (subject {}, unit {})", subjectId, subjectUnitId);

        return cheatSheetDataService.getAll(subjectId, subjectUnitId, false).stream().map(cheatSheetMapper::toListDto).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CheatSheetDto getPublicSheet(long id) throws MathtexpediaNotFoundException {
        logger.info("Fetching public cheat sheet with id: {}", id);

        CheatSheet sheet = cheatSheetDataService.getById(id)
                .filter(CheatSheet::isVisible)
                .orElseThrow(() -> new MathtexpediaNotFoundException(NOT_FOUND_MESSAGE + id));

        return cheatSheetMapper.toIndexDto(sheet);
    }

    /** Sin transacción de solo lectura: registrar la apertura escribe en {@code user_event}. */
    @Override
    public CheatSheetDto getFullSheet(long id, UserProfile user)
            throws MathtexpediaNotFoundException, MathtexpediaUnauthorizedException, MathtexpediaPlanRequiredException {
        logger.info("Fetching full cheat sheet with id: {}", id);

        boolean admin = user != null && UserRole.ADMIN.equals(user.getRole());

        CheatSheet sheet = cheatSheetDataService.getById(id)
                .filter(found -> admin || found.isVisible())
                .orElseThrow(() -> new MathtexpediaNotFoundException(NOT_FOUND_MESSAGE + id));

        accessPolicy.checkFullAccess(sheet.getAccessLevel(), user, false);

        if (user != null)
            recordViewEvent(sheet, user);

        return cheatSheetMapper.toFullDto(sheet);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CheatSheetDto importSheet(ImportCheatSheetDto dto) throws MathtexpediaInvalidException, MathtexpediaNotFoundException {
        logger.info("Importing cheat sheet with title: {}", dto.getTitle());

        String title = validateTitle(dto.getTitle());
        String description = validateDescription(dto.getDescription());
        List<CheatSheetSection> sections = validateSections(dto.getSections());

        CheatSheet sheet = new CheatSheet();
        sheet.setTitle(title);
        sheet.setDescription(description);
        sheet.setSections(sections);
        sheet.setAccessLevel(dto.getAccessLevel() != null ? dto.getAccessLevel() : AccessLevel.REGISTERED);
        sheet.setLastTimeEdited(Instant.now());
        sheet.setVisible(false);
        resolveSubjectAndUnit(sheet, dto.getSubjectId(), dto.getSubjectUnitId());

        if (Boolean.TRUE.equals(dto.getPublish()))
            publish(sheet);

        return cheatSheetMapper.toFullDto(cheatSheetDataService.create(sheet));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CheatSheetDto update(long id, UpdateCheatSheetDto dto) throws MathtexpediaInvalidException, MathtexpediaNotFoundException {
        logger.info("Updating cheat sheet with id: {}", id);

        CheatSheet sheet = cheatSheetDataService.getById(id)
                .orElseThrow(() -> new MathtexpediaNotFoundException(NOT_FOUND_MESSAGE + id));

        String title = validateTitle(dto.getTitle());
        String description = validateDescription(dto.getDescription());
        List<CheatSheetSection> sections = validateSections(dto.getSections());

        sheet.setTitle(title);
        sheet.setDescription(description);
        sheet.setSections(sections);
        if (dto.getAccessLevel() != null)
            sheet.setAccessLevel(dto.getAccessLevel());
        sheet.setLastTimeEdited(Instant.now());
        resolveSubjectAndUnit(sheet, dto.getSubjectId(), dto.getSubjectUnitId());

        CheatSheet updated = cheatSheetDataService.update(sheet);

        // Si cambia de asignatura o de tema, los pasos de ruta que la usaban dejan de ser válidos
        studyPathDataService.deleteByCheatSheetIdOutsideScope(id, sheet.getSubject().getId(),
                sheet.getSubjectUnit() == null ? null : sheet.getSubjectUnit().getId());

        return cheatSheetMapper.toFullDto(updated);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CheatSheetDto setVisibility(long id, boolean visible) throws MathtexpediaInvalidException, MathtexpediaNotFoundException {
        logger.info("Setting visibility of cheat sheet {} to {}", id, visible);

        CheatSheet sheet = cheatSheetDataService.getById(id)
                .orElseThrow(() -> new MathtexpediaNotFoundException(NOT_FOUND_MESSAGE + id));

        if (sheet.isVisible() == visible)
            return cheatSheetMapper.toListDto(sheet);

        if (visible)
            publish(sheet);
        else
            sheet.setVisible(false);

        return cheatSheetMapper.toListDto(cheatSheetDataService.update(sheet));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(long id) throws MathtexpediaNotFoundException {
        logger.info("Deleting cheat sheet with id: {}", id);

        CheatSheet sheet = cheatSheetDataService.getById(id)
                .orElseThrow(() -> new MathtexpediaNotFoundException(NOT_FOUND_MESSAGE + id));

        cheatSheetDataService.delete(sheet);
    }

    /** Cuenta como "hecha" en las rutas de estudio, igual que abrir un PDF. Un fallo aquí no debe impedir leer la chuleta. */
    private void recordViewEvent(CheatSheet sheet, UserProfile user) {
        try {
            userEventService.record(userAccountService.getOrProvision(user), EventType.CHEATSHEET_VIEWED,
                    Map.of("cheatSheetId", sheet.getId()));
        } catch (MathtexpediaUnauthorizedException e) {
            logger.warn("User {} is not authorized to be recorded viewing cheat sheet {}", user.getId(), sheet.getId());
        }
    }

    /** Hace visible la chuleta. Solo la primera publicación fija {@code publishedAt}. */
    private void publish(CheatSheet sheet) throws MathtexpediaInvalidFieldException {
        if (sheet.getSections().isEmpty())
            throw new MathtexpediaInvalidFieldException("sections", "a cheat sheet without sections cannot be published");

        sheet.setVisible(true);
        if (sheet.getPublishedAt() == null) {
            Instant now = Instant.now();
            sheet.setPublishedAt(now);
            sheet.setLastTimeEdited(now);
        }
    }

    private void resolveSubjectAndUnit(CheatSheet target, Long subjectId, Long subjectUnitId)
            throws MathtexpediaInvalidException, MathtexpediaNotFoundException {
        if (subjectId == null)
            throw new MathtexpediaInvalidFieldException("subjectId", "is required");

        Subject subject = subjectDataService.getById(subjectId)
                .orElseThrow(() -> new MathtexpediaNotFoundException("Subject not found with id: " + subjectId));
        target.setSubject(subject);

        if (subjectUnitId == null) {
            target.setSubjectUnit(null);
            return;
        }

        SubjectUnit unit = subjectUnitDataService.getById(subjectUnitId)
                .orElseThrow(() -> new MathtexpediaNotFoundException("Subject unit not found with id: " + subjectUnitId));

        if (!Objects.equals(unit.getSubject().getId(), subjectId))
            throw new MathtexpediaInvalidFieldException("subjectUnitId", "does not belong to subject with id: " + subjectId);

        target.setSubjectUnit(unit);
    }

    private String validateTitle(String title) throws MathtexpediaInvalidFieldException {
        return requiredText("title", title, MAX_TITLE);
    }

    private String validateDescription(String description) throws MathtexpediaInvalidFieldException {
        return optionalText("description", description, MAX_DESCRIPTION);
    }

    /** Devuelve las secciones con los textos recortados. Falla en el primer campo incorrecto, diciendo cuál es. */
    private List<CheatSheetSection> validateSections(List<CheatSheetSection> sections) throws MathtexpediaInvalidFieldException {
        if (sections == null)
            throw new MathtexpediaInvalidFieldException("sections", "is required");
        if (sections.isEmpty())
            throw new MathtexpediaInvalidFieldException("sections", "must have at least 1 section");
        if (sections.size() > MAX_SECTIONS)
            throw new MathtexpediaInvalidFieldException("sections", "must have at most " + MAX_SECTIONS + " sections");

        List<CheatSheetSection> clean = new ArrayList<>();
        for (int i = 0; i < sections.size(); i++) {
            String sectionField = "sections[" + i + "]";
            CheatSheetSection section = sections.get(i);

            if (section == null)
                throw new MathtexpediaInvalidFieldException(sectionField, "must not be null");

            String title = requiredText(sectionField + ".title", section.title(), MAX_TITLE);
            List<CheatSheetBlock> blocks = section.blocks();

            if (blocks == null)
                throw new MathtexpediaInvalidFieldException(sectionField + ".blocks", "is required");
            if (blocks.isEmpty())
                throw new MathtexpediaInvalidFieldException(sectionField + ".blocks", "must have at least 1 block");
            if (blocks.size() > MAX_BLOCKS_PER_SECTION)
                throw new MathtexpediaInvalidFieldException(sectionField + ".blocks", "must have at most " + MAX_BLOCKS_PER_SECTION + " blocks");

            List<CheatSheetBlock> cleanBlocks = new ArrayList<>();
            for (int j = 0; j < blocks.size(); j++) {
                String blockField = sectionField + ".blocks[" + j + "]";
                CheatSheetBlock block = blocks.get(j);

                if (block == null)
                    throw new MathtexpediaInvalidFieldException(blockField, "must not be null");

                CheatSheetBlockType type = CheatSheetBlockType.fromJson(block.type())
                        .orElseThrow(() -> new MathtexpediaInvalidFieldException(blockField + ".type",
                                block.type() == null ? "is required" : "must be one of: " + CheatSheetBlockType.allowedValues()));

                cleanBlocks.add(new CheatSheetBlock(
                        type.jsonValue(),
                        optionalText(blockField + ".title", block.title(), MAX_TITLE),
                        requiredText(blockField + ".content", block.content(), MAX_BLOCK_CONTENT)));
            }

            clean.add(new CheatSheetSection(title, cleanBlocks));
        }
        return clean;
    }

    private static String requiredText(String field, String value, int maxLength) throws MathtexpediaInvalidFieldException {
        if (value == null || value.isBlank())
            throw new MathtexpediaInvalidFieldException(field, "must not be blank");
        return checkedLength(field, value.trim(), maxLength);
    }

    /** Un texto vacío o en blanco se guarda como null. */
    private static String optionalText(String field, String value, int maxLength) throws MathtexpediaInvalidFieldException {
        if (value == null || value.isBlank())
            return null;
        return checkedLength(field, value.trim(), maxLength);
    }

    private static String checkedLength(String field, String value, int maxLength) throws MathtexpediaInvalidFieldException {
        if (value.length() > maxLength)
            throw new MathtexpediaInvalidFieldException(field, "must have at most " + maxLength + " characters");
        return value;
    }
}
