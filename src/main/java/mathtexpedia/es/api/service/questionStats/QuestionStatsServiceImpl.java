package mathtexpedia.es.api.service.questionStats;

import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.model.questionStats.OptionStatsDto;
import mathtexpedia.es.api.domain.model.questionStats.QuestionStatsDto;
import mathtexpedia.es.api.persistence.option.Option;
import mathtexpedia.es.api.persistence.option.OptionDataService;
import mathtexpedia.es.api.persistence.question.Question;
import mathtexpedia.es.api.persistence.question.QuestionDataService;
import mathtexpedia.es.api.persistence.quiz.QuizDataService;
import mathtexpedia.es.api.persistence.questionStats.QuestionAnswerTotals;
import mathtexpedia.es.api.persistence.questionStats.QuestionOptionStats;
import mathtexpedia.es.api.persistence.questionStats.QuestionStatsDataService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class QuestionStatsServiceImpl implements QuestionStatsService {

    private final Logger logger = LoggerFactory.getLogger(QuestionStatsServiceImpl.class);
    private final QuestionStatsDataService questionStatsDataService;
    private final QuestionDataService questionDataService;
    private final OptionDataService optionDataService;
    private final QuizDataService quizDataService;

    public QuestionStatsServiceImpl(QuestionStatsDataService questionStatsDataService, QuestionDataService questionDataService, OptionDataService optionDataService, QuizDataService quizDataService) {
        this.questionStatsDataService = questionStatsDataService;
        this.questionDataService = questionDataService;
        this.optionDataService = optionDataService;
        this.quizDataService = quizDataService;
    }

    @Override
    @Transactional
    public void recordFirstAttempt(Map<Long, Long> selectedOptionByQuestion) {
        selectedOptionByQuestion.forEach((questionId, optionId) -> {
            if (optionId != null)
                questionStatsDataService.recordPick(questionId, optionId);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, Double> getSuccessRates(Collection<Long> questionIds) {
        Map<Long, Double> rates = new HashMap<>();
        for (QuestionAnswerTotals totals : questionStatsDataService.getTotals(questionIds)) {
            Double rate = successRate(totals.totalAnswers(), totals.correctAnswers());
            if (rate != null)
                rates.put(totals.questionId(), rate);
        }
        return rates;
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuestionStatsDto> getQuizStats(long quizId) throws MathtexpediaNotFoundException {
        logger.info("Fetching question stats for quizId: {}", quizId);

        quizDataService.getById(quizId)
                .orElseThrow(() -> new MathtexpediaNotFoundException("Quiz not found with id: " + quizId));

        Map<Long, Map<Long, Long>> picks = new HashMap<>();
        for (QuestionOptionStats row : questionStatsDataService.getByQuizId(quizId))
            picks.computeIfAbsent(row.getQuestionId(), id -> new HashMap<>()).put(row.getOptionId(), row.getPicks());

        List<QuestionStatsDto> stats = new ArrayList<>();
        for (Question question : questionDataService.getAllQuestionsByQuizId(quizId)) {
            Map<Long, Long> questionPicks = picks.getOrDefault(question.getId(), Map.of());
            List<Option> options = optionDataService.getOptionsByQuestionId(question.getId());

            // Solo cuentan las opciones actuales de la pregunta
            long total = options.stream().mapToLong(o -> questionPicks.getOrDefault(o.getId(), 0L)).sum();
            long correct = options.stream().filter(Option::isCorrect).mapToLong(o -> questionPicks.getOrDefault(o.getId(), 0L)).sum();
            boolean enough = total >= MIN_ANSWERS;

            List<OptionStatsDto> optionStats = options.stream()
                    .map(o -> {
                        long count = questionPicks.getOrDefault(o.getId(), 0L);
                        return new OptionStatsDto(o.getId(), o.getText(), o.isCorrect(), count,
                                enough ? percentage(count, total) : null);
                    })
                    .toList();

            stats.add(new QuestionStatsDto(question.getId(), question.getText(), question.getPosition(), total,
                    successRate(total, correct), optionStats));
        }

        // Las más falladas primero; las que aún no tienen datos suficientes, al final
        stats.sort(Comparator.comparing(QuestionStatsDto::getSuccessRate, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparingInt(QuestionStatsDto::getPosition));
        return stats;
    }

    private static Double successRate(long total, long correct) {
        return total >= MIN_ANSWERS ? percentage(correct, total) : null;
    }

    private static double percentage(long part, long total) {
        return Math.round(part * 1000.0 / total) / 10.0;
    }
}
