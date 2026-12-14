package mathtexpedia.es.api.service.simulation;

import mathtexpedia.es.api.domain.exception.MathtexpediaConflictException;
import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidFieldException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.model.attemptAnswer.AttemptAnswerSubmissionDto;
import mathtexpedia.es.api.domain.model.quizAttempt.SubmitQuizAttemptDto;
import mathtexpedia.es.api.domain.model.simulation.SimulationResultDto;
import mathtexpedia.es.api.domain.model.simulation.SimulationStartDto;
import mathtexpedia.es.api.domain.model.simulation.StartSimulationDto;
import mathtexpedia.es.api.domain.security.UserProfile;
import mathtexpedia.es.api.persistence.option.Option;
import mathtexpedia.es.api.persistence.option.OptionDataService;
import mathtexpedia.es.api.persistence.question.Question;
import mathtexpedia.es.api.persistence.question.QuestionDataService;
import mathtexpedia.es.api.persistence.quiz.Quiz;
import mathtexpedia.es.api.persistence.simulation.Simulation;
import mathtexpedia.es.api.persistence.simulation.SimulationCandidate;
import mathtexpedia.es.api.persistence.simulation.SimulationDataService;
import mathtexpedia.es.api.persistence.subject.Subject;
import mathtexpedia.es.api.persistence.subject.SubjectDataService;
import mathtexpedia.es.api.persistence.subjectUnit.SubjectUnit;
import mathtexpedia.es.api.persistence.subjectUnit.SubjectUnitDataService;
import mathtexpedia.es.api.persistence.user.UserAccount;
import mathtexpedia.es.api.service.option.OptionMapper;
import mathtexpedia.es.api.service.question.QuestionMapper;
import mathtexpedia.es.api.service.questionStats.QuestionStatsService;
import mathtexpedia.es.api.service.userAccount.UserAccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class SimulationServiceImplTest {

    private final SimulationDataService simulations = mock(SimulationDataService.class);
    private final SubjectDataService subjects = mock(SubjectDataService.class);
    private final SubjectUnitDataService units = mock(SubjectUnitDataService.class);
    private final QuestionDataService questions = mock(QuestionDataService.class);
    private final OptionDataService options = mock(OptionDataService.class);
    private final QuestionStatsService stats = mock(QuestionStatsService.class);
    private final UserAccountService accounts = mock(UserAccountService.class);
    private final SimulationServiceImpl service = new SimulationServiceImpl(simulations, subjects, units, questions, options,
            new QuestionMapper(new OptionMapper()), stats, accounts);

    private final UserProfile user = new UserProfile("u@x", "ROLE_USER", "ext-1");
    private final Subject subject = new Subject();

    @BeforeEach
    void setUp() throws Exception {
        subject.setId(22L);
        subject.setName("Estadística");
        UserAccount account = new UserAccount();
        account.setId(1L);
        when(accounts.getOrProvision(user)).thenReturn(account);
        when(subjects.getById(22L)).thenReturn(Optional.of(subject));
        when(simulations.create(any())).thenAnswer(invocation -> {
            Simulation s = invocation.getArgument(0);
            s.setId(17L);
            return s;
        });
        when(stats.getSuccessRates(anyCollection())).thenReturn(Map.of());
    }

    private StartSimulationDto request(int count) {
        StartSimulationDto dto = new StartSimulationDto();
        dto.setSubjectId(22L);
        dto.setQuestionCount(count);
        return dto;
    }

    private MathtexpediaInvalidFieldException rejected(StartSimulationDto dto) {
        return assertThrows(MathtexpediaInvalidFieldException.class, () -> service.start(dto, user));
    }

    private static Question question(long id, SubjectUnit unit) {
        Quiz quiz = new Quiz();
        quiz.setSubjectUnit(unit);
        Question q = new Question();
        q.setId(id);
        q.setText("p" + id);
        q.setQuiz(quiz);
        return q;
    }

    private static Option option(long id, boolean correct, Question question) {
        Option o = new Option();
        o.setId(id);
        o.setQuestion(question);
        o.setText("o" + id);
        o.setCorrect(correct);
        return o;
    }

    private static SubjectUnit unit(long id, String name, int position) {
        SubjectUnit u = new SubjectUnit();
        u.setId(id);
        u.setName(name);
        u.setPosition(position);
        return u;
    }

    /** Pregunta n con dos opciones: 10n (correcta) y 10n+1. */
    private void stubQuestion(Question q) {
        long n = q.getId();
        when(questions.getQuestionById(n)).thenReturn(Optional.of(q));
        when(options.getOptionsByQuestionId(n)).thenReturn(List.of(option(n * 10, true, q), option(n * 10 + 1, false, q)));
    }

    @Test
    void startValidatesTheRequestNamingTheField() {
        assertEquals("questionCount", rejected(request(9)).getField());
        assertEquals("questionCount", rejected(request(51)).getField());

        StartSimulationDto noCount = request(10);
        noCount.setQuestionCount(null);
        assertEquals("questionCount", rejected(noCount).getField());

        StartSimulationDto noSubject = request(10);
        noSubject.setSubjectId(null);
        assertEquals("subjectId", rejected(noSubject).getField());

        StartSimulationDto badTime = request(10);
        badTime.setTimeLimitMinutes(181);
        assertEquals("timeLimitMinutes", rejected(badTime).getField());

        StartSimulationDto foreignUnit = request(10);
        SubjectUnit other = unit(9, "x", 0);
        Subject otherSubject = new Subject();
        otherSubject.setId(99L);
        other.setSubject(otherSubject);
        when(units.getById(9L)).thenReturn(Optional.of(other));
        foreignUnit.setSubjectUnitIds(List.of(9L));
        assertEquals("subjectUnitIds[0]", rejected(foreignUnit).getField());

        verify(simulations, never()).create(any());
    }

    @Test
    void startFailsWhenThereAreNotEnoughVisibleQuestions() {
        List<SimulationCandidate> few = new ArrayList<>();
        for (int i = 1; i <= 12; i++)
            few.add(new SimulationCandidate(i, null));
        when(simulations.getCandidates(22L, List.of())).thenReturn(few);

        MathtexpediaInvalidFieldException error = rejected(request(20));

        assertEquals("questionCount", error.getField());
        assertTrue(error.getDetail().contains("12"));
    }

    @Test
    void startWithoutTimeLimitNeverExpiresAndServesQuestionsWithoutAnswers() throws Exception {
        List<SimulationCandidate> pool = new ArrayList<>();
        for (int i = 1; i <= 15; i++) {
            pool.add(new SimulationCandidate(i, null));
            stubQuestion(question(i, null));
        }
        when(simulations.getCandidates(22L, List.of())).thenReturn(pool);

        SimulationStartDto started = service.start(request(10), user);

        assertEquals(17L, started.getSimulationId());
        assertNull(started.getExpiresAt());
        assertEquals(10, started.getQuestions().size());
        assertEquals(2, started.getQuestions().get(0).getOptions().size());
    }

    @Test
    void startWithTimeLimitSetsExpiresAt() throws Exception {
        List<SimulationCandidate> pool = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            pool.add(new SimulationCandidate(i, null));
            stubQuestion(question(i, null));
        }
        when(simulations.getCandidates(22L, List.of())).thenReturn(pool);
        StartSimulationDto dto = request(10);
        dto.setTimeLimitMinutes(30);

        SimulationStartDto started = service.start(dto, user);

        assertEquals(30 * 60, started.getExpiresAt().getEpochSecond() - started.getStartedAt().getEpochSecond());
    }

    private Simulation served(Instant expiresAt) {
        SubjectUnit t1 = unit(1, "Tema 1", 1);
        SubjectUnit t2 = unit(2, "Tema 2", 2);
        List<Long> ids = new ArrayList<>();
        for (long i = 1; i <= 4; i++) {
            stubQuestion(question(i, i <= 2 ? t2 : (i == 3 ? t1 : null)));
            ids.add(i);
        }
        Simulation s = new Simulation();
        s.setId(17L);
        s.setSubject(subject);
        s.setQuestionIds(ids);
        s.setStartedAt(Instant.now().minusSeconds(3600));
        s.setExpiresAt(expiresAt);
        when(simulations.getByIdAndUserId(17L, 1L)).thenReturn(Optional.of(s));
        return s;
    }

    private static SubmitQuizAttemptDto answers(Long... optionIds) {
        List<AttemptAnswerSubmissionDto> list = new ArrayList<>();
        for (int i = 0; i < optionIds.length; i++)
            list.add(new AttemptAnswerSubmissionDto((long) i + 1, optionIds[i]));
        return new SubmitQuizAttemptDto(list);
    }

    @Test
    void submitCorrectsAndBreaksDownByTopic() throws Exception {
        served(null);

        // 1 correcta (10), 2 incorrecta (21), 3 correcta (30), 4 sin responder
        SimulationResultDto result = service.submit(17L, answers(10L, 21L, 30L, null), user);

        assertEquals(2, result.getCorrectAnswers());
        assertEquals(1, result.getIncorrectAnswers());
        assertEquals(1, result.getUnansweredQuestions());
        assertFalse(result.isOutOfTime());
        assertEquals(4, result.getAnswers().size());
        // Tema 1, Tema 2 y, al final, sin tema
        assertEquals(java.util.Arrays.asList(1L, 2L, null), result.getTopics().stream().map(t -> t.subjectUnitId()).toList());
        assertEquals(1, result.getTopics().get(0).correctAnswers());
        assertEquals(1, result.getTopics().get(1).correctAnswers());
        assertEquals(1, result.getTopics().get(1).incorrectAnswers());
        assertEquals(1, result.getTopics().get(2).unansweredQuestions());
        assertEquals((2 - 1.0) / 4 * 10, result.getScore(), 1e-9);
        verify(simulations).update(any());
    }

    @Test
    void lateSubmissionIsCorrectedButFlaggedOnlyAfterTheGrace() throws Exception {
        served(Instant.now().minusSeconds(10));
        assertFalse(service.submit(17L, answers(10L, 20L, 30L, 40L), user).isOutOfTime());

        served(Instant.now().minusSeconds(120));
        SimulationResultDto late = service.submit(17L, answers(10L, 20L, 30L, 40L), user);
        assertTrue(late.isOutOfTime());
        assertEquals(10.0, late.getScore(), 1e-9);
    }

    @Test
    void submitTwiceIsAConflictAndOtherUsersSimulationIsNotFound() {
        Simulation s = served(null);
        s.setSubmittedAt(Instant.now());

        assertThrows(MathtexpediaConflictException.class, () -> service.submit(17L, answers(10L), user));
        assertThrows(MathtexpediaNotFoundException.class, () -> service.submit(99L, answers(10L), user));
    }

    @Test
    void answersToQuestionsThatWereNotServedAreIgnored() throws Exception {
        served(null);
        SubmitQuizAttemptDto dto = new SubmitQuizAttemptDto(List.of(new AttemptAnswerSubmissionDto(777L, 1L)));

        SimulationResultDto result = service.submit(17L, dto, user);

        assertEquals(4, result.getTotalQuestions());
        assertEquals(4, result.getUnansweredQuestions());
        assertEquals(0.0, result.getScore());
        verify(questions, never()).getQuestionById(777L);
    }
}
