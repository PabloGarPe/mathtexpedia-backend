package mathtexpedia.es.api.service.questionStats;

import mathtexpedia.es.api.domain.model.questionStats.QuestionStatsDto;
import mathtexpedia.es.api.persistence.option.Option;
import mathtexpedia.es.api.persistence.option.OptionDataService;
import mathtexpedia.es.api.persistence.question.Question;
import mathtexpedia.es.api.persistence.question.QuestionDataService;
import mathtexpedia.es.api.persistence.questionStats.QuestionAnswerTotals;
import mathtexpedia.es.api.persistence.questionStats.QuestionOptionStats;
import mathtexpedia.es.api.persistence.questionStats.QuestionStatsDataService;
import mathtexpedia.es.api.persistence.quiz.Quiz;
import mathtexpedia.es.api.persistence.quiz.QuizDataService;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

class QuestionStatsServiceImplTest {

    private final QuestionStatsDataService stats = mock(QuestionStatsDataService.class);
    private final QuestionDataService questions = mock(QuestionDataService.class);
    private final OptionDataService options = mock(OptionDataService.class);
    private final QuizDataService quizzes = mock(QuizDataService.class);
    private final QuestionStatsServiceImpl service = new QuestionStatsServiceImpl(stats, questions, options, quizzes);

    private static Question question(long id, int position) {
        Question q = new Question();
        q.setId(id);
        q.setText("p" + id);
        q.setPosition(position);
        return q;
    }

    private static Option option(long id, boolean correct) {
        Option o = new Option();
        o.setId(id);
        o.setText("o" + id);
        o.setCorrect(correct);
        return o;
    }

    private static QuestionOptionStats picks(long questionId, long optionId, long picks) {
        QuestionOptionStats s = new QuestionOptionStats();
        s.setQuestionId(questionId);
        s.setOptionId(optionId);
        s.setPicks(picks);
        return s;
    }

    @Test
    void recordFirstAttemptSkipsUnansweredQuestions() {
        Map<Long, Long> selected = new HashMap<>();
        selected.put(1L, 11L);
        selected.put(2L, null);

        service.recordFirstAttempt(selected);

        verify(stats).recordPick(1L, 11L);
        verify(stats, never()).recordPick(eq(2L), anyLong());
    }

    @Test
    void successRatesHideQuestionsBelowTheMinimum() {
        when(stats.getTotals(List.of(1L, 2L))).thenReturn(List.of(
                new QuestionAnswerTotals(1, 10, 3),
                new QuestionAnswerTotals(2, 9, 9)));

        Map<Long, Double> rates = service.getSuccessRates(List.of(1L, 2L));

        assertEquals(Map.of(1L, 30.0), rates);
    }

    @Test
    void quizStatsPutTheMostFailedFirstAndQuestionsWithoutDataLast() throws Exception {
        when(quizzes.getById(1L)).thenReturn(Optional.of(new Quiz()));
        when(questions.getAllQuestionsByQuizId(1L)).thenReturn(List.of(question(1, 1), question(2, 2), question(3, 3)));
        // p1: 8 de 12 aciertan; p2: 3 de 10; p3: sin respuestas
        when(options.getOptionsByQuestionId(1L)).thenReturn(List.of(option(11, true), option(12, false)));
        when(options.getOptionsByQuestionId(2L)).thenReturn(List.of(option(21, true), option(22, false)));
        when(options.getOptionsByQuestionId(3L)).thenReturn(List.of(option(31, true), option(32, false)));
        when(stats.getByQuizId(1L)).thenReturn(List.of(
                picks(1, 11, 8), picks(1, 12, 4), picks(2, 21, 3), picks(2, 22, 7),
                picks(2, 99, 5))); // opción que ya no existe: no cuenta

        List<QuestionStatsDto> result = service.getQuizStats(1L);

        assertEquals(List.of(2L, 1L, 3L), result.stream().map(QuestionStatsDto::getQuestionId).toList());
        assertEquals(30.0, result.get(0).getSuccessRate());
        assertEquals(10, result.get(0).getTotalAnswers());
        assertEquals(70.0, result.get(0).getOptions().get(1).getPercentage());
        assertEquals(66.7, result.get(1).getSuccessRate());
        assertNull(result.get(2).getSuccessRate());
        assertNull(result.get(2).getOptions().get(0).getPercentage());
        assertEquals(0, result.get(2).getOptions().get(0).getPicks());
    }
}
