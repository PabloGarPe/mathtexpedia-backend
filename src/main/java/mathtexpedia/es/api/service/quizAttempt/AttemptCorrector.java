package mathtexpedia.es.api.service.quizAttempt;

import mathtexpedia.es.api.domain.model.attemptAnswer.AttemptAnswerResultDto;
import mathtexpedia.es.api.domain.model.attemptAnswer.AttemptAnswerSubmissionDto;
import mathtexpedia.es.api.domain.model.option.OptionDto;
import mathtexpedia.es.api.domain.model.question.QuestionForCorrectionDto;
import mathtexpedia.es.api.domain.model.quizAttempt.QuizAttemptResultDto;
import mathtexpedia.es.api.domain.model.quizAttempt.SubmitQuizAttemptDto;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Corrige unas respuestas contra una lista de preguntas: nota sobre 10 (los fallos restan 1/(n-1) de acierto) y
 * corrección de cada pregunta. Lo comparten los intentos de cuestionario, los repasos y los simulacros.
 */
public final class AttemptCorrector {

    private AttemptCorrector() {
    }

    public static QuizAttemptResultDto correct(List<QuestionForCorrectionDto> questions, SubmitQuizAttemptDto dto) {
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
