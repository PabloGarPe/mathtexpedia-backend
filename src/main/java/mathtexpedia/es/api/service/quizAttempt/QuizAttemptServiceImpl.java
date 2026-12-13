package mathtexpedia.es.api.service.quizAttempt;

import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.attemptAnswer.AttemptAnswerResultDto;
import mathtexpedia.es.api.domain.model.attemptAnswer.AttemptAnswerSubmissionDto;
import mathtexpedia.es.api.domain.model.option.OptionDto;
import mathtexpedia.es.api.domain.model.question.QuestionForCorrectionDto;
import mathtexpedia.es.api.domain.model.quiz.QuizForCorrectionDto;
import mathtexpedia.es.api.domain.model.quizAttempt.*;
import mathtexpedia.es.api.domain.security.UserProfile;
import mathtexpedia.es.api.domain.security.UserRole;
import mathtexpedia.es.api.persistence.attemptAnswer.AttemptAnswer;
import mathtexpedia.es.api.persistence.attemptAnswer.AttemptAnswerDataService;
import mathtexpedia.es.api.persistence.option.Option;
import mathtexpedia.es.api.persistence.option.OptionDataService;
import mathtexpedia.es.api.persistence.question.Question;
import mathtexpedia.es.api.persistence.question.QuestionDataService;
import mathtexpedia.es.api.persistence.quiz.Quiz;
import mathtexpedia.es.api.persistence.quiz.QuizDataService;
import mathtexpedia.es.api.persistence.quizAttempt.LeaderboardRow;
import mathtexpedia.es.api.persistence.quizAttempt.QuizAttempt;
import mathtexpedia.es.api.persistence.quizAttempt.QuizAttemptDataService;
import mathtexpedia.es.api.persistence.user.UserAccount;
import mathtexpedia.es.api.service.question.QuestionMapper;
import mathtexpedia.es.api.service.questionStats.QuestionStatsService;
import mathtexpedia.es.api.service.quiz.QuizService;
import mathtexpedia.es.api.service.userAccount.UserAccountService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class QuizAttemptServiceImpl implements QuizAttemptService {

    private static final String QUIZ_NOT_FOUND_MESSAGE = "Quiz not found with id: ";
    private static final int MAX_REVIEW_QUESTIONS = 50;

    private final Logger logger = LoggerFactory.getLogger(QuizAttemptServiceImpl.class);
    private final QuizService quizService;
    private final UserAccountService userAccountService;
    private final QuizDataService quizDataService;
    private final QuizAttemptDataService quizAttemptDataService;
    private final QuestionDataService questionDataService;
    private final OptionDataService optionDataService;
    private final AttemptAnswerDataService attemptAnswerDataService;
    private final QuizAttemptMapper quizAttemptMapper;
    private final QuestionMapper questionMapper;
    private final QuestionStatsService questionStatsService;

    public QuizAttemptServiceImpl(QuizService quizService, UserAccountService userAccountService, QuizDataService quizDataService, QuizAttemptDataService quizAttemptDataService, QuestionDataService questionDataService, OptionDataService optionDataService, AttemptAnswerDataService attemptAnswerDataService, QuizAttemptMapper quizAttemptMapper, QuestionMapper questionMapper, QuestionStatsService questionStatsService) {
        this.quizService = quizService;
        this.userAccountService = userAccountService;
        this.quizDataService = quizDataService;
        this.quizAttemptDataService = quizAttemptDataService;
        this.questionDataService = questionDataService;
        this.optionDataService = optionDataService;
        this.attemptAnswerDataService = attemptAnswerDataService;
        this.quizAttemptMapper = quizAttemptMapper;
        this.questionMapper = questionMapper;
        this.questionStatsService = questionStatsService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public QuizAttemptResultDto submitAttempt(long quizId, SubmitQuizAttemptDto dto, UserProfile user) throws MathtexpediaNotFoundException, MathtexpediaUnauthorizedException {
        logger.info("Submitting quiz attempt for quizId: {}, userId: {}", quizId, user.getId());

        Quiz quiz = findAccessibleQuiz(quizId, user);

        QuizForCorrectionDto quizForCorrection = quizService.getQuizForCorrection(quizId);
        QuizAttemptResultDto result = correctAnswers(quizForCorrection.getQuestions(), dto);

        UserAccount account = userAccountService.getOrProvision(user);

        int attemptNumber = (int) quizAttemptDataService.countByQuizIdAndUserId(quizId, account.getId()) + 1;
        double adjustedScore = AttemptScoreCalculator.adjustedScore(result.getScore(), attemptNumber);

        QuizAttempt attempt = new QuizAttempt();
        attempt.setUser(account);
        attempt.setQuiz(quiz);
        attempt.setScore(result.getScore());
        attempt.setTotalQuestions(result.getTotalQuestions());
        attempt.setSubmittedAt(Instant.now());
        attempt.setCorrectAnswers(result.getCorrectAnswers());
        attempt.setUnansweredQuestions(result.getUnansweredQuestions());
        attempt.setAttemptNumber(attemptNumber);
        attempt.setAdjustedScore(adjustedScore);

        QuizAttempt savedAttempt = quizAttemptDataService.createQuizAttempt(attempt);
        result.setId(savedAttempt.getId());
        result.setAttemptNumber(attemptNumber);
        result.setAdjustedScore(adjustedScore);

        for (AttemptAnswerResultDto answerResult : result.getAnswers()) {
            AttemptAnswer answerEntity = new AttemptAnswer();
            answerEntity.setAttempt(savedAttempt);
            answerEntity.setCorrect(answerResult.isCorrect());

            Question question = questionDataService.getQuestionById(answerResult.getQuestionId())
                    .orElseThrow(() -> new MathtexpediaNotFoundException("Question not found with id: " + answerResult.getQuestionId()));
            answerEntity.setQuestion(question);

            if (answerResult.getSelectedOptionId() != null) {
                Option selectedOption = optionDataService.getOptionById(answerResult.getSelectedOptionId())
                        .orElseThrow(() -> new MathtexpediaNotFoundException("Option not found with id: " + answerResult.getSelectedOptionId()));
                answerEntity.setSelectedOption(selectedOption);
            }

            attemptAnswerDataService.saveAttempt(answerEntity);
        }

        // Solo el primer intento de cada usuario cuenta para las estadísticas, y solo en cuestionarios publicados
        // (los administradores pueden probar los ocultos sin ensuciarlas)
        if (attemptNumber == 1 && quiz.isVisible())
            questionStatsService.recordFirstAttempt(selectedOptionsByQuestion(quizForCorrection.getQuestions(), dto));

        addSuccessRates(result);
        return result;
    }

    @Override
    public Page<QuizAttemptDto> getMyAttempts(UserProfile user, Pageable pageable) throws MathtexpediaUnauthorizedException {
        logger.info("Fetching all quizzes attempts for userId: {}", user.getId());

        UserAccount account = userAccountService.getOrProvision(user);

        return quizAttemptDataService.getByUserId(account.getId(), pageable)
                .map(quizAttemptMapper::toDto);
    }

    @Override
    public List<QuizAttemptDto> getAttemptsForQuiz(long quizId, UserProfile user) throws MathtexpediaUnauthorizedException, MathtexpediaNotFoundException {
        logger.info("Fetching all attempts for quizId: {}, userId: {}", quizId, user.getId());

        UserAccount account = userAccountService.getOrProvision(user);
        findAccessibleQuiz(quizId, user);

        return quizAttemptDataService.getByQuizIdAndUserId(quizId, account.getId())
                .stream()
                .map(quizAttemptMapper::toDto)
                .toList();
    }

    @Override
    public QuizAttemptStatsDto getMyStats(UserProfile user) throws MathtexpediaUnauthorizedException {
        logger.info("Fetching quiz attempt stats for userId: {}", user.getId());

        UserAccount account = userAccountService.getOrProvision(user);

        return quizAttemptMapper.toDto(quizAttemptDataService.getStatsByUserId(account.getId()));
    }

    @Override
    public QuizAttemptStatsDto getMyStatsForQuiz(long quizId, UserProfile user) throws MathtexpediaUnauthorizedException, MathtexpediaNotFoundException {
        logger.info("Fetching quiz attempt stats for quizId: {}, userId: {}", quizId, user.getId());

        UserAccount account = userAccountService.getOrProvision(user);
        findAccessibleQuiz(quizId, user);

        return quizAttemptMapper.toDto(quizAttemptDataService.getStatsByQuizIdAndUserId(quizId, account.getId()));
    }

    @Override
    public Page<LeaderboardEntryDto> getLeaderboardForQuiz(long quizId, Pageable pageable, boolean includeHidden) throws MathtexpediaNotFoundException {
        logger.info("Fetching leaderboard for quizId: {}", quizId);

        quizDataService.getById(quizId)
                .filter(quiz -> includeHidden || quiz.isVisible())
                .orElseThrow(() -> new MathtexpediaNotFoundException(QUIZ_NOT_FOUND_MESSAGE + quizId));

        Page<LeaderboardRow> rows = quizAttemptDataService.getLeaderboardForQuiz(quizId, pageable);
        List<LeaderboardEntryDto> content = new ArrayList<>();

        List<LeaderboardRow> rowList = rows.getContent();
        for (int i = 0; i < rowList.size(); i++) {
            LeaderboardRow row = rowList.get(i);
            int rank = (int) pageable.getOffset() + i + 1;
            content.add(new LeaderboardEntryDto(row.getUserId(), row.getUsername(), row.getAvatarUpdatedAt() != null,
                    row.getAvatarUpdatedAt(), row.getBestAdjustedScore(), rank));
        }

        return new PageImpl<>(content, pageable, rows.getTotalElements());
    }

    @Override
    public List<ReviewQuestionDto> getReviewQuestions(Long subjectId, ReviewMode mode, int limit, UserProfile user) throws MathtexpediaUnauthorizedException {
        logger.info("Fetching review questions for userId: {}, subjectId: {}, mode: {}", user.getId(), subjectId, mode);

        UserAccount account = userAccountService.getOrProvision(user);

        List<Long> failedIds = new ArrayList<>(attemptAnswerDataService.getFailedQuestionIds(account.getId(), subjectId));
        if (mode == ReviewMode.ANY_FAILED)
            Collections.shuffle(failedIds);

        int size = Math.clamp(limit, 1, MAX_REVIEW_QUESTIONS);
        List<ReviewQuestionDto> questions = new ArrayList<>();
        for (Long questionId : failedIds.stream().limit(size).toList()) {
            questionDataService.getQuestionById(questionId).ifPresent(question ->
                    questions.add(questionMapper.toReviewDto(question, optionDataService.getOptionsByQuestionId(questionId))));
        }
        return questions;
    }

    @Override
    public QuizAttemptResultDto submitReview(SubmitQuizAttemptDto dto, UserProfile user) throws MathtexpediaNotFoundException, MathtexpediaInvalidException, MathtexpediaUnauthorizedException {
        logger.info("Submitting review for userId: {}", user.getId());

        userAccountService.getOrProvision(user);

        List<Long> questionIds = dto.getAnswers().stream()
                .map(AttemptAnswerSubmissionDto::getQuestionId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (questionIds.isEmpty() || questionIds.size() > MAX_REVIEW_QUESTIONS)
            throw new MathtexpediaInvalidException("A review must have between 1 and " + MAX_REVIEW_QUESTIONS + " questions");

        List<QuestionForCorrectionDto> questions = new ArrayList<>();
        for (Long questionId : questionIds) {
            Question question = questionDataService.getQuestionById(questionId)
                    .filter(q -> q.getQuiz().isVisible())
                    .orElseThrow(() -> new MathtexpediaNotFoundException("Question not found with id: " + questionId));
            questions.add(questionMapper.toCorrectionDto(question, optionDataService.getOptionsByQuestionId(questionId)));
        }

        QuizAttemptResultDto result = correctAnswers(questions, dto);
        addSuccessRates(result);
        return result;
    }

    /** Opción elegida en cada pregunta; se descartan las no respondidas y las que no pertenecen a la pregunta. */
    private Map<Long, Long> selectedOptionsByQuestion(List<QuestionForCorrectionDto> questions, SubmitQuizAttemptDto dto) {
        Map<Long, Long> selected = new HashMap<>();
        for (QuestionForCorrectionDto question : questions) {
            dto.getAnswers().stream()
                    .filter(a -> Objects.equals(a.getQuestionId(), question.getId()) && a.getSelectedOptionId() != null)
                    .findFirst()
                    .map(AttemptAnswerSubmissionDto::getSelectedOptionId)
                    .filter(optionId -> question.getOptions().stream().anyMatch(o -> Objects.equals(o.getId(), optionId)))
                    .ifPresent(optionId -> selected.put(question.getId(), optionId));
        }
        return selected;
    }

    private void addSuccessRates(QuizAttemptResultDto result) {
        Map<Long, Double> rates = questionStatsService.getSuccessRates(
                result.getAnswers().stream().map(AttemptAnswerResultDto::getQuestionId).toList());
        result.getAnswers().forEach(answer -> answer.setSuccessRate(rates.get(answer.getQuestionId())));
    }

    /** Los cuestionarios ocultos no existen para los no administradores. */
    private Quiz findAccessibleQuiz(long quizId, UserProfile user) throws MathtexpediaNotFoundException {
        boolean admin = UserRole.ADMIN.equals(user.getRole());
        return quizDataService.getById(quizId)
                .filter(quiz -> admin || quiz.isVisible())
                .orElseThrow(() -> new MathtexpediaNotFoundException(QUIZ_NOT_FOUND_MESSAGE + quizId));
    }

    private QuizAttemptResultDto correctAnswers(List<QuestionForCorrectionDto> questions, SubmitQuizAttemptDto dto) {
        QuizAttemptResultDto result = new QuizAttemptResultDto();
        result.setTotalQuestions(questions.size());

        double rawScore = 0;
        List<AttemptAnswerResultDto> answers = new ArrayList<>();

        for (QuestionForCorrectionDto question : questions) {
            Long correctOptionId = question.getOptions().stream()
                    .filter(OptionDto::isCorrect)
                    .findFirst()
                    .map(OptionDto::getId)
                    .orElse(null);

            Long selectedOptionId = dto.getAnswers().stream()
                    .filter(a -> Objects.equals(a.getQuestionId(), question.getId()))
                    .findFirst()
                    .map(AttemptAnswerSubmissionDto::getSelectedOptionId)
                    .orElse(null);

            boolean answered = selectedOptionId != null;
            boolean isCorrect = answered && Objects.equals(selectedOptionId, correctOptionId);

            if (!answered) {
                result.setUnansweredQuestions(result.getUnansweredQuestions() + 1);
            } else if (isCorrect) {
                result.setCorrectAnswers(result.getCorrectAnswers() + 1);
                rawScore += 1;
            } else {
                result.setIncorrectAnswers(result.getIncorrectAnswers() + 1);
                int optionCount = question.getOptions().size();
                if (optionCount > 1) {
                    rawScore -= 1.0 / (optionCount - 1);
                }
            }

            answers.add(new AttemptAnswerResultDto(
                    question.getId(),
                    selectedOptionId,
                    correctOptionId,
                    isCorrect,
                    question.getExplanation(),
                    null
            ));
        }

        result.setScore(Math.max(0, (rawScore / result.getTotalQuestions()) * 10));
        result.setPercentage((result.getCorrectAnswers() * 100.0) / result.getTotalQuestions());
        result.setAnswers(answers);

        return result;
    }
}
