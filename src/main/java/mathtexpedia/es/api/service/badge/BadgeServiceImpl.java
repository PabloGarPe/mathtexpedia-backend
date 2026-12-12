package mathtexpedia.es.api.service.badge;

import mathtexpedia.es.api.domain.exception.MathtexpediaNotFoundException;
import mathtexpedia.es.api.domain.exception.MathtexpediaUnauthorizedException;
import mathtexpedia.es.api.domain.model.badge.Badge;
import mathtexpedia.es.api.domain.model.badge.BadgeDto;
import mathtexpedia.es.api.domain.model.badge.BadgeMetric;
import mathtexpedia.es.api.domain.model.badge.UserBadgesDto;
import mathtexpedia.es.api.domain.model.userAccount.UserStatus;
import mathtexpedia.es.api.domain.security.UserProfile;
import mathtexpedia.es.api.persistence.user.UserAccount;
import mathtexpedia.es.api.persistence.user.UserAccountDataService;
import mathtexpedia.es.api.persistence.studyActivity.StudyActivityDataService;
import mathtexpedia.es.api.persistence.userBadge.BadgeMetricsDataService;
import mathtexpedia.es.api.persistence.userBadge.UserBadgeDataService;
import mathtexpedia.es.api.service.streak.StudyStreakCalculator;
import mathtexpedia.es.api.service.streak.StudyStreakServiceImpl;
import mathtexpedia.es.api.service.userAccount.UserAccountService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Las insignias se evalúan al consultarlas: se calculan las métricas del usuario, se guardan las que ya cumple y aún no tenía
 * y se devuelve el catálogo completo. No hay ningún sitio más que las conceda, así que una insignia nueva en el catálogo
 * llega a quien ya la merecía en su siguiente consulta.
 */
@Service
public class BadgeServiceImpl implements BadgeService {

    static final int POINTS_PER_LEVEL = 50;

    private final Logger logger = LoggerFactory.getLogger(BadgeServiceImpl.class);
    private final UserAccountService userAccountService;
    private final UserAccountDataService userAccountDataService;
    private final BadgeMetricsDataService badgeMetricsDataService;
    private final UserBadgeDataService userBadgeDataService;
    private final StudyActivityDataService studyActivityDataService;

    public BadgeServiceImpl(UserAccountService userAccountService, UserAccountDataService userAccountDataService,
                            BadgeMetricsDataService badgeMetricsDataService, UserBadgeDataService userBadgeDataService,
                            StudyActivityDataService studyActivityDataService) {
        this.userAccountService = userAccountService;
        this.userAccountDataService = userAccountDataService;
        this.badgeMetricsDataService = badgeMetricsDataService;
        this.userBadgeDataService = userBadgeDataService;
        this.studyActivityDataService = studyActivityDataService;
    }

    @Override
    @Transactional
    public UserBadgesDto getMyBadges(UserProfile user) throws MathtexpediaUnauthorizedException {
        logger.info("Fetching badges for userId: {}", user.getId());

        return evaluate(userAccountService.getOrProvision(user));
    }

    @Override
    @Transactional
    public UserBadgesDto getBadgesOfUser(long userId) throws MathtexpediaNotFoundException {
        logger.info("Fetching badges of user with id: {}", userId);

        UserAccount account = userAccountDataService.getById(userId)
                .filter(u -> u.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new MathtexpediaNotFoundException("User not found with id: " + userId));

        return evaluate(account);
    }

    private UserBadgesDto evaluate(UserAccount account) {
        long userId = account.getId();

        Map<BadgeMetric, Long> metrics = new EnumMap<>(BadgeMetric.class);
        metrics.put(BadgeMetric.QUIZZES_COMPLETED, badgeMetricsDataService.countCompletedQuizzes(userId));
        metrics.put(BadgeMetric.PERFECT_QUIZZES, badgeMetricsDataService.countPerfectQuizzes(userId));
        metrics.put(BadgeMetric.CORRECT_ANSWERS, badgeMetricsDataService.countCorrectAnswers(userId));
        metrics.put(BadgeMetric.BEST_STREAK, badgeMetricsDataService.getBestStreak(userId));
        metrics.put(BadgeMetric.SUBJECTS_COMPLETED, badgeMetricsDataService.countCompletedSubjects(userId));
        metrics.put(BadgeMetric.PDFS_VIEWED, badgeMetricsDataService.countDistinctPdfsViewed(userId));
        metrics.put(BadgeMetric.COMMENTS_PUBLISHED, badgeMetricsDataService.countPublishedComments(userId));
        metrics.put(BadgeMetric.PDF_VOTES, badgeMetricsDataService.countPdfVotes(userId));
        metrics.put(BadgeMetric.LEAGUE_PODIUMS, badgeMetricsDataService.countLeaguePodiums(userId));
        metrics.put(BadgeMetric.LEAGUE_WINS, badgeMetricsDataService.countLeagueWins(userId));
        metrics.put(BadgeMetric.STUDY_STREAK, (long) StudyStreakCalculator
                .calculate(studyActivityDataService.getStudyDays(userId), LocalDate.now(StudyStreakServiceImpl.ZONE)).getLongestStreak());
        metrics.put(BadgeMetric.PROFILE_COMPLETED, account.getProfileCompletedAt() != null ? 1L : 0L);

        Map<Badge, Instant> unlocked = new EnumMap<>(Badge.class);
        unlocked.putAll(userBadgeDataService.getUnlockedAt(userId));

        Instant now = Instant.now();
        List<Badge> newlyUnlocked = new ArrayList<>();
        for (Badge badge : Badge.values()) {
            if (!unlocked.containsKey(badge) && metrics.get(badge.getMetric()) >= badge.getThreshold())
                newlyUnlocked.add(badge);
        }
        if (!newlyUnlocked.isEmpty()) {
            userBadgeDataService.unlockIfAbsent(userId, newlyUnlocked, now);
            unlocked.putAll(userBadgeDataService.getUnlockedAt(userId));
        }

        List<BadgeDto> badges = new ArrayList<>();
        int points = 0;
        for (Badge badge : Badge.values()) {
            Instant unlockedAt = unlocked.get(badge);
            if (unlockedAt != null)
                points += badge.getPoints();
            badges.add(new BadgeDto(badge, badge.getMetric(), badge.getThreshold(), badge.getPoints(),
                    metrics.get(badge.getMetric()), unlockedAt != null, unlockedAt));
        }

        int level = 1 + points / POINTS_PER_LEVEL;
        return new UserBadgesDto(userId, level, points, POINTS_PER_LEVEL, POINTS_PER_LEVEL - points % POINTS_PER_LEVEL,
                unlocked.size(), Badge.values().length, badges);
    }
}
