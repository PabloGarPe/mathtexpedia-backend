package mathtexpedia.es.api.service.cheatSheet;

import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidFieldException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaPlanRequiredException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.access.AccessLevel;
import mathtexpedia.es.api.domain.model.cheatSheet.CheatSheetBlock;
import mathtexpedia.es.api.domain.model.cheatSheet.CheatSheetDto;
import mathtexpedia.es.api.domain.model.cheatSheet.CheatSheetSection;
import mathtexpedia.es.api.domain.model.cheatSheet.ImportCheatSheetDto;
import mathtexpedia.es.api.domain.security.UserProfile;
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
import mathtexpedia.es.api.service.subject.SubjectMapper;
import mathtexpedia.es.api.service.subjectUnit.SubjectUnitMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CheatSheetServiceImplTest {

    private final CheatSheetDataService sheets = mock(CheatSheetDataService.class);
    private final SubjectDataService subjects = mock(SubjectDataService.class);
    private final SubjectUnitDataService units = mock(SubjectUnitDataService.class);
    private final SubjectMapper subjectMapper = mock(SubjectMapper.class);
    private final SubjectUnitMapper unitMapper = mock(SubjectUnitMapper.class);
    private final CheatSheetServiceImpl service = new CheatSheetServiceImpl(
            sheets, subjects, units, new CheatSheetMapper(subjectMapper, unitMapper), new AccessPolicy(),
            mock(UserEventService.class), mock(UserAccountService.class), mock(StudyPathDataService.class));

    private final Subject subject = new Subject();

    @BeforeEach
    void setUp() {
        subject.setId(22L);
        when(subjects.getById(22L)).thenReturn(Optional.of(subject));
        when(sheets.create(any(CheatSheet.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(sheets.update(any(CheatSheet.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private static CheatSheetBlock block(String type, String content) {
        return new CheatSheetBlock(type, null, content);
    }

    private static CheatSheetSection section(String title, CheatSheetBlock... blocks) {
        return new CheatSheetSection(title, List.of(blocks));
    }

    private static ImportCheatSheetDto valid() {
        ImportCheatSheetDto dto = new ImportCheatSheetDto();
        dto.setSubjectId(22L);
        dto.setTitle("Variables aleatorias");
        dto.setSections(List.of(section("Discretas", block("formula", "$x$"))));
        return dto;
    }

    private MathtexpediaInvalidFieldException rejected(ImportCheatSheetDto dto) {
        return assertThrows(MathtexpediaInvalidFieldException.class, () -> service.importSheet(dto));
    }

    private static CheatSheet sheet(boolean visible, AccessLevel level) {
        CheatSheet sheet = new CheatSheet();
        sheet.setId(5L);
        sheet.setTitle("t");
        sheet.setSubject(new Subject());
        sheet.setVisible(visible);
        sheet.setAccessLevel(level);
        sheet.setSections(List.of(section("A", block("note", "x"))));
        return sheet;
    }

    @Test
    void importCreatesHiddenRegisteredSheetAndNormalizesText() throws Exception {
        ImportCheatSheetDto dto = valid();
        dto.setTitle("  Variables aleatorias ");
        dto.setDescription("   ");
        dto.setSections(List.of(section(" Discretas ", new CheatSheetBlock("FORMULA", "  ", " $x$ "))));

        CheatSheetDto created = service.importSheet(dto);

        assertFalse(created.isVisible());
        assertNull(created.getPublishedAt());
        assertEquals(AccessLevel.REGISTERED, created.getAccessLevel());
        assertEquals("Variables aleatorias", created.getTitle());
        assertNull(created.getDescription());
        CheatSheetBlock saved = created.getSections().get(0).blocks().get(0);
        assertEquals("Discretas", created.getSections().get(0).title());
        assertEquals("formula", saved.type());
        assertNull(saved.title());
        assertEquals("$x$", saved.content());
    }

    @Test
    void importWithPublishMakesItVisible() throws Exception {
        ImportCheatSheetDto dto = valid();
        dto.setPublish(true);

        CheatSheetDto created = service.importSheet(dto);

        assertTrue(created.isVisible());
        assertNotNull(created.getPublishedAt());
    }

    @Test
    void errorsNameTheFailingField() {
        ImportCheatSheetDto noTitle = valid();
        noTitle.setTitle(" ");
        assertEquals("title", rejected(noTitle).getField());

        ImportCheatSheetDto longTitle = valid();
        longTitle.setTitle("x".repeat(121));
        assertEquals("title", rejected(longTitle).getField());

        ImportCheatSheetDto noSubject = valid();
        noSubject.setSubjectId(null);
        assertEquals("subjectId", rejected(noSubject).getField());

        ImportCheatSheetDto noSections = valid();
        noSections.setSections(null);
        assertEquals("sections", rejected(noSections).getField());

        ImportCheatSheetDto emptySections = valid();
        emptySections.setSections(List.of());
        assertEquals("sections", rejected(emptySections).getField());

        ImportCheatSheetDto badType = valid();
        badType.setSections(List.of(section("A", block("formula", "x"), block("lemma", "y"))));
        MathtexpediaInvalidFieldException typeError = rejected(badType);
        assertEquals("sections[0].blocks[1].type", typeError.getField());
        assertTrue(typeError.getDetail().contains("definition"));

        ImportCheatSheetDto longContent = valid();
        longContent.setSections(List.of(section("A", block("note", "ok")), section("B", block("note", "x".repeat(2001)))));
        assertEquals("sections[1].blocks[0].content", rejected(longContent).getField());

        ImportCheatSheetDto noBlocks = valid();
        noBlocks.setSections(List.of(new CheatSheetSection("A", List.of())));
        assertEquals("sections[0].blocks", rejected(noBlocks).getField());

        ImportCheatSheetDto blankSectionTitle = valid();
        blankSectionTitle.setSections(List.of(section("", block("note", "x"))));
        assertEquals("sections[0].title", rejected(blankSectionTitle).getField());

        verify(sheets, never()).create(any());
    }

    @Test
    void limitsAreEnforced() throws Exception {
        List<CheatSheetSection> twentyOne = IntStream.range(0, 21).mapToObj(i -> section("S" + i, block("note", "x"))).toList();
        ImportCheatSheetDto tooManySections = valid();
        tooManySections.setSections(twentyOne);
        assertEquals("sections", rejected(tooManySections).getField());

        List<CheatSheetBlock> thirtyOne = Collections.nCopies(31, block("note", "x"));
        ImportCheatSheetDto tooManyBlocks = valid();
        tooManyBlocks.setSections(List.of(new CheatSheetSection("A", thirtyOne)));
        assertEquals("sections[0].blocks", rejected(tooManyBlocks).getField());

        ImportCheatSheetDto atTheLimit = valid();
        atTheLimit.setSections(IntStream.range(0, 20)
                .mapToObj(i -> new CheatSheetSection("S" + i, Collections.nCopies(30, block("note", "x".repeat(2000))))).toList());
        assertEquals(20, service.importSheet(atTheLimit).getSectionCount());
    }

    @Test
    void unitMustBelongToTheSubject() {
        SubjectUnit unit = new SubjectUnit();
        unit.setId(105L);
        Subject other = new Subject();
        other.setId(99L);
        unit.setSubject(other);
        when(units.getById(105L)).thenReturn(Optional.of(unit));

        ImportCheatSheetDto dto = valid();
        dto.setSubjectUnitId(105L);

        assertEquals("subjectUnitId", rejected(dto).getField());
    }

    @Test
    void unknownSubjectIs404() {
        ImportCheatSheetDto dto = valid();
        dto.setSubjectId(7L);
        when(subjects.getById(7L)).thenReturn(Optional.empty());

        assertThrows(MathtexpediaNotFoundException.class, () -> service.importSheet(dto));
    }

    @Test
    void publishingRequiresSectionsAndOnlyTheFirstPublicationSetsTheDate() throws Exception {
        CheatSheet hidden = sheet(false, AccessLevel.REGISTERED);
        when(sheets.getById(5L)).thenReturn(Optional.of(hidden));

        CheatSheetDto published = service.setVisibility(5L, true);
        assertTrue(published.isVisible());
        assertNotNull(published.getPublishedAt());

        var firstDate = hidden.getPublishedAt();
        service.setVisibility(5L, false);
        service.setVisibility(5L, true);
        assertEquals(firstDate, hidden.getPublishedAt());

        CheatSheet empty = sheet(false, AccessLevel.REGISTERED);
        empty.setSections(List.of());
        when(sheets.getById(6L)).thenReturn(Optional.of(empty));
        assertEquals("sections", assertThrows(MathtexpediaInvalidFieldException.class, () -> service.setVisibility(6L, true)).getField());
    }

    @Test
    void hiddenSheetsOnlyExistForAdmins() throws Exception {
        when(sheets.getById(5L)).thenReturn(Optional.of(sheet(false, AccessLevel.REGISTERED)));
        UserProfile user = new UserProfile("u@x", "ROLE_USER", "1");
        UserProfile admin = new UserProfile("a@x", "ROLE_ADMIN", "2");

        assertThrows(MathtexpediaNotFoundException.class, () -> service.getPublicSheet(5L));
        assertThrows(MathtexpediaNotFoundException.class, () -> service.getFullSheet(5L, user));
        assertNotNull(service.getFullSheet(5L, admin).getSections());
    }

    @Test
    void accessLevelDecidesWhoReadsTheFullSheet() throws Exception {
        UserProfile user = new UserProfile("u@x", "ROLE_USER", "1");
        UserProfile admin = new UserProfile("a@x", "ROLE_ADMIN", "2");

        when(sheets.getById(5L)).thenReturn(Optional.of(sheet(true, AccessLevel.PUBLIC)));
        assertNotNull(service.getFullSheet(5L, null).getSections());

        when(sheets.getById(5L)).thenReturn(Optional.of(sheet(true, AccessLevel.REGISTERED)));
        assertThrows(MathtexpediaUnauthorizedException.class, () -> service.getFullSheet(5L, null));
        assertNotNull(service.getFullSheet(5L, user).getSections());

        when(sheets.getById(5L)).thenReturn(Optional.of(sheet(true, AccessLevel.PREMIUM)));
        assertThrows(MathtexpediaPlanRequiredException.class, () -> service.getFullSheet(5L, user));
        assertNotNull(service.getFullSheet(5L, admin).getSections());
    }

    @Test
    void publicSheetCarriesTheIndexButNotTheSections() throws Exception {
        when(sheets.getById(5L)).thenReturn(Optional.of(sheet(true, AccessLevel.REGISTERED)));

        CheatSheetDto dto = service.getPublicSheet(5L);

        assertEquals(List.of("A"), dto.getIndex());
        assertNull(dto.getSections());
    }
}
