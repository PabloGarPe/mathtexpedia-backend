package mathtexpedia.es.api.service.simulation;

import mathtexpedia.es.api.domain.exception.MathtexpediaConflictException;
import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidFieldException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.attemptAnswer.AttemptAnswerResultDto;
import mathtexpedia.es.api.domain.model.question.QuestionForAttemptDto;
import mathtexpedia.es.api.domain.model.question.QuestionForCorrectionDto;
import mathtexpedia.es.api.domain.model.quizAttempt.QuizAttemptResultDto;
import mathtexpedia.es.api.domain.model.quizAttempt.SubmitQuizAttemptDto;
import mathtexpedia.es.api.domain.model.simulation.SimulationResultDto;
import mathtexpedia.es.api.domain.model.simulation.SimulationStartDto;
import mathtexpedia.es.api.domain.model.simulation.SimulationSummaryDto;
import mathtexpedia.es.api.domain.model.simulation.SimulationTopicResultDto;
import mathtexpedia.es.api.domain.model.simulation.StartSimulationDto;
import mathtexpedia.es.api.domain.security.UserProfile;
import mathtexpedia.es.api.persistence.option.OptionDataService;
import mathtexpedia.es.api.persistence.question.Question;
import mathtexpedia.es.api.persistence.question.QuestionDataService;
import mathtexpedia.es.api.persistence.simulation.Simulation;
import mathtexpedia.es.api.persistence.simulation.SimulationCandidate;
import mathtexpedia.es.api.persistence.simulation.SimulationDataService;
import mathtexpedia.es.api.persistence.subject.Subject;
import mathtexpedia.es.api.persistence.subject.SubjectDataService;
import mathtexpedia.es.api.persistence.subjectUnit.SubjectUnit;
import mathtexpedia.es.api.persistence.subjectUnit.SubjectUnitDataService;
import mathtexpedia.es.api.persistence.user.UserAccount;
import mathtexpedia.es.api.service.question.QuestionMapper;
import mathtexpedia.es.api.service.questionStats.QuestionStatsService;
import mathtexpedia.es.api.service.quizAttempt.AttemptCorrector;
import mathtexpedia.es.api.service.userAccount.UserAccountService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

@Service
public class SimulationServiceImpl implements SimulationService {

    private final Logger logger = LoggerFactory.getLogger(SimulationServiceImpl.class);

    private final SimulationDataService simulationDataService;
    private final SubjectDataService subjectDataService;
    private final SubjectUnitDataService subjectUnitDataService;
    private final QuestionDataService questionDataService;
    private final OptionDataService optionDataService;
    private final QuestionMapper questionMapper;
    private final QuestionStatsService questionStatsService;
    private final UserAccountService userAccountService;
    private final Random random = new Random();

    public SimulationServiceImpl(SimulationDataService simulationDataService, SubjectDataService subjectDataService,
                                 SubjectUnitDataService subjectUnitDataService, QuestionDataService questionDataService,
                                 OptionDataService optionDataService, QuestionMapper questionMapper,
                                 QuestionStatsService questionStatsService, UserAccountService userAccountService) {
        this.simulationDataService = simulationDataService;
        this.subjectDataService = subjectDataService;
        this.subjectUnitDataService = subjectUnitDataService;
        this.questionDataService = questionDataService;
        this.optionDataService = optionDataService;
        this.questionMapper = questionMapper;
        this.questionStatsService = questionStatsService;
        this.userAccountService = userAccountService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SimulationStartDto start(StartSimulationDto dto, UserProfile user)
            throws MathtexpediaInvalidException, MathtexpediaNotFoundException, MathtexpediaUnauthorizedException {
        logger.info("Starting simulation for userId: {}", user.getId());

        UserAccount account = userAccountService.getOrProvision(user);

        if (dto.getSubjectId() == null)
            throw new MathtexpediaInvalidFieldException("subjectId", "is required");
        Subject subject = subjectDataService.getById(dto.getSubjectId())
                .orElseThrow(() -> new MathtexpediaNotFoundException("Subject not found with id: " + dto.getSubjectId()));

        Integer questionCount = dto.getQuestionCount();
        if (questionCount == null || questionCount < MIN_QUESTIONS || questionCount > MAX_QUESTIONS)
            throw new MathtexpediaInvalidFieldException("questionCount", "must be between " + MIN_QUESTIONS + " and " + MAX_QUESTIONS);

        Integer timeLimit = dto.getTimeLimitMinutes();
        if (timeLimit != null && (timeLimit < 1 || timeLimit > MAX_TIME_LIMIT_MINUTES))
            throw new MathtexpediaInvalidFieldException("timeLimitMinutes", "must be between 1 and " + MAX_TIME_LIMIT_MINUTES);

        List<Long> unitIds = validateUnits(subject.getId(), dto.getSubjectUnitIds());

        List<SimulationCandidate> candidates = simulationDataService.getCandidates(subject.getId(), unitIds);
        if (candidates.size() < questionCount)
            throw new MathtexpediaInvalidFieldException("questionCount",
                    "only " + candidates.size() + " questions are available for the selected subject/topics");

        List<Long> questionIds = SimulationSampler.sample(candidates, questionCount, random);

        List<QuestionForAttemptDto> questions = new ArrayList<>();
        List<Long> served = new ArrayList<>();
        for (Long questionId : questionIds) {
            // Una pregunta borrada entre la consulta y ahora simplemente no se sirve
            questionDataService.getQuestionById(questionId).ifPresent(question -> {
                served.add(questionId);
                questions.add(questionMapper.toAttemptDto(question, optionDataService.getOptionsByQuestionId(questionId)));
            });
        }
        if (served.size() < MIN_QUESTIONS)
            throw new MathtexpediaInvalidFieldException("questionCount", "not enough questions are available right now, try again");

        Instant now = Instant.now();
        Simulation simulation = new Simulation();
        simulation.setUser(account);
        simulation.setSubject(subject);
        simulation.setQuestionIds(served);
        simulation.setTotalQuestions(served.size());
        simulation.setTimeLimitMinutes(timeLimit);
        simulation.setStartedAt(now);
        simulation.setExpiresAt(timeLimit == null ? null : now.plusSeconds(timeLimit * 60L));
        Simulation saved = simulationDataService.create(simulation);

        return new SimulationStartDto(saved.getId(), subject.getId(), saved.getStartedAt(), saved.getTimeLimitMinutes(),
                saved.getExpiresAt(), questions);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SimulationResultDto submit(long simulationId, SubmitQuizAttemptDto dto, UserProfile user)
            throws MathtexpediaNotFoundException, MathtexpediaConflictException, MathtexpediaUnauthorizedException {
        logger.info("Submitting simulation {} for userId: {}", simulationId, user.getId());

        UserAccount account = userAccountService.getOrProvision(user);

        Simulation simulation = simulationDataService.getByIdAndUserId(simulationId, account.getId())
                .orElseThrow(() -> new MathtexpediaNotFoundException("Simulation not found with id: " + simulationId));

        if (simulation.getSubmittedAt() != null)
            throw new MathtexpediaConflictException("Simulation with id: " + simulationId + " has already been submitted");

        // Solo cuentan las preguntas servidas; las borradas desde entonces no se corrigen
        List<Question> questions = new ArrayList<>();
        List<QuestionForCorrectionDto> forCorrection = new ArrayList<>();
        for (Long questionId : simulation.getQuestionIds()) {
            questionDataService.getQuestionById(questionId).ifPresent(question -> {
                questions.add(question);
                forCorrection.add(questionMapper.toCorrectionDto(question, optionDataService.getOptionsByQuestionId(questionId)));
            });
        }
        if (forCorrection.isEmpty())
            throw new MathtexpediaNotFoundException("The questions of simulation " + simulationId + " no longer exist");

        SubmitQuizAttemptDto submission = dto == null || dto.getAnswers() == null ? new SubmitQuizAttemptDto(List.of()) : dto;
        QuizAttemptResultDto corrected = AttemptCorrector.correct(forCorrection, submission);

        Instant now = Instant.now();
        boolean outOfTime = simulation.getExpiresAt() != null
                && now.isAfter(simulation.getExpiresAt().plusSeconds(GRACE_SECONDS));

        List<SimulationTopicResultDto> topics = topicBreakdown(questions, corrected.getAnswers());

        simulation.setSubmittedAt(now);
        simulation.setScore(corrected.getScore());
        simulation.setTotalQuestions(corrected.getTotalQuestions());
        simulation.setCorrectAnswers(corrected.getCorrectAnswers());
        simulation.setIncorrectAnswers(corrected.getIncorrectAnswers());
        simulation.setUnansweredQuestions(corrected.getUnansweredQuestions());
        simulation.setOutOfTime(outOfTime);
        simulation.setTopics(topics);
        simulationDataService.update(simulation);

        Map<Long, Double> rates = questionStatsService.getSuccessRates(
                corrected.getAnswers().stream().map(AttemptAnswerResultDto::getQuestionId).toList());
        corrected.getAnswers().forEach(answer -> answer.setSuccessRate(rates.get(answer.getQuestionId())));

        return new SimulationResultDto(simulation.getId(), corrected.getScore(), corrected.getTotalQuestions(),
                corrected.getCorrectAnswers(), corrected.getIncorrectAnswers(), corrected.getUnansweredQuestions(),
                corrected.getPercentage(), outOfTime, simulation.getExpiresAt(), now, topics, corrected.getAnswers());
    }

    @Override
    public List<SimulationSummaryDto> getMySimulations(Long subjectId, UserProfile user) throws MathtexpediaUnauthorizedException {
        logger.info("Fetching simulations of userId: {} (subject {})", user.getId(), subjectId);

        UserAccount account = userAccountService.getOrProvision(user);

        return simulationDataService.getSubmittedByUserId(account.getId(), subjectId, HISTORY_LIMIT).stream()
                .map(s -> new SimulationSummaryDto(s.getId(), s.getSubject().getId(), s.getSubject().getName(), s.getStartedAt(),
                        s.getSubmittedAt(), s.getScore(), s.getTotalQuestions(), s.getCorrectAnswers(), s.getIncorrectAnswers(),
                        s.getUnansweredQuestions(), s.getTimeLimitMinutes(), s.isOutOfTime(), s.getTopics()))
                .toList();
    }

    /** Quita repetidos y comprueba que cada tema existe y es de la asignatura. */
    private List<Long> validateUnits(long subjectId, List<Long> subjectUnitIds) throws MathtexpediaInvalidFieldException {
        if (subjectUnitIds == null || subjectUnitIds.isEmpty())
            return List.of();

        List<Long> unique = new ArrayList<>(new LinkedHashSet<>(subjectUnitIds));
        for (int i = 0; i < subjectUnitIds.size(); i++) {
            Long unitId = subjectUnitIds.get(i);
            String field = "subjectUnitIds[" + i + "]";

            if (unitId == null)
                throw new MathtexpediaInvalidFieldException(field, "must not be null");

            SubjectUnit unit = subjectUnitDataService.getById(unitId).orElse(null);
            if (unit == null || !Objects.equals(unit.getSubject().getId(), subjectId))
                throw new MathtexpediaInvalidFieldException(field, "is not a topic of subject with id: " + subjectId);
        }
        return unique;
    }

    /** Aciertos, fallos y sin responder por tema, con los temas por su posición y las preguntas sin tema al final. */
    private List<SimulationTopicResultDto> topicBreakdown(List<Question> questions, List<AttemptAnswerResultDto> answers) {
        Map<Long, AttemptAnswerResultDto> answerByQuestion = new LinkedHashMap<>();
        answers.forEach(answer -> answerByQuestion.put(answer.getQuestionId(), answer));

        Map<Long, int[]> counts = new LinkedHashMap<>();
        Map<Long, SubjectUnit> units = new LinkedHashMap<>();
        for (Question question : questions) {
            SubjectUnit unit = question.getQuiz().getSubjectUnit();
            Long key = unit == null ? null : unit.getId();
            units.putIfAbsent(key, unit);

            // 0 = total, 1 = aciertos, 2 = fallos, 3 = sin responder
            int[] row = counts.computeIfAbsent(key, k -> new int[4]);
            AttemptAnswerResultDto answer = answerByQuestion.get(question.getId());
            row[0]++;
            if (answer == null || answer.getSelectedOptionId() == null)
                row[3]++;
            else if (answer.isCorrect())
                row[1]++;
            else
                row[2]++;
        }

        return counts.entrySet().stream()
                .sorted(Comparator.comparing((Map.Entry<Long, int[]> e) -> e.getKey() == null)
                        .thenComparingInt(e -> units.get(e.getKey()) == null ? 0 : units.get(e.getKey()).getPosition())
                        .thenComparing(e -> e.getKey() == null ? 0L : e.getKey()))
                .map(e -> new SimulationTopicResultDto(e.getKey(),
                        units.get(e.getKey()) == null ? null : units.get(e.getKey()).getName(),
                        e.getValue()[0], e.getValue()[1], e.getValue()[2], e.getValue()[3]))
                .toList();
    }
}
