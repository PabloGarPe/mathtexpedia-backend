package mathtexpedia.es.api.service.quizAttempt;

import mathtexpedia.es.api.domain.exception.MathtexpediaInvalidException;
import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.quizAttempt.*;
import mathtexpedia.es.api.domain.security.UserProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface QuizAttemptService {

    QuizAttemptResultDto submitAttempt(long quizId, SubmitQuizAttemptDto dto, UserProfile user) throws MathtexpediaNotFoundException, MathtexpediaUnauthorizedException;

    Page<QuizAttemptDto> getMyAttempts(UserProfile user, Pageable pageable) throws MathtexpediaUnauthorizedException;

    List<QuizAttemptDto> getAttemptsForQuiz(long quizId, UserProfile user) throws MathtexpediaUnauthorizedException, MathtexpediaNotFoundException;

    QuizAttemptStatsDto getMyStats(UserProfile user) throws MathtexpediaUnauthorizedException;

    QuizAttemptStatsDto getMyStatsForQuiz(long quizId, UserProfile user) throws MathtexpediaUnauthorizedException, MathtexpediaNotFoundException;

    /**
     * Estadísticas del usuario por cuestionario, del último intento al más antiguo; solo los que ha intentado. Sin filtros, todos
     * los que ha intentado; con {@code subjectId}, los de esa asignatura; con {@code quizIds}, esos (una lista vacía da una lista
     * vacía). Los ocultos solo los ven los administradores.
     *
     * @throws MathtexpediaInvalidException si se pasan {@code subjectId} y {@code quizIds} a la vez o hay demasiados ids
     */
    List<QuizUserStatsDto> getMyQuizStats(Long subjectId, List<Long> quizIds, UserProfile user)
            throws MathtexpediaUnauthorizedException, MathtexpediaInvalidException;

    Page<LeaderboardEntryDto> getLeaderboardForQuiz(long quizId, Pageable pageable, boolean includeHidden) throws MathtexpediaNotFoundException;

    List<ReviewQuestionDto> getReviewQuestions(Long subjectId, ReviewMode mode, int limit, UserProfile user) throws MathtexpediaUnauthorizedException;

    QuizAttemptResultDto submitReview(SubmitQuizAttemptDto dto, UserProfile user) throws MathtexpediaNotFoundException, MathtexpediaInvalidException, MathtexpediaUnauthorizedException;
}
