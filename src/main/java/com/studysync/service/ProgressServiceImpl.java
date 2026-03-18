package com.studysync.service;

import com.studysync.dto.AnalyticsResponse;
import com.studysync.dto.FreezeResponse;
import com.studysync.dto.ProgressResponse;
import com.studysync.dto.StreakDayInfo;
import com.studysync.dto.StreakResponse;
import com.studysync.dto.TopicProgress;
import com.studysync.dto.TopicTimeStats;
import com.studysync.dto.WeeklyDay;
import com.studysync.entity.LearningSession;
import com.studysync.entity.StreakFreeze;
import com.studysync.entity.StreakLog;
import com.studysync.entity.User;
import com.studysync.repository.LearningSessionRepository;
import com.studysync.repository.StreakFreezeRepository;
import com.studysync.repository.StreakLogRepository;
import com.studysync.repository.UserRepository;
import com.studysync.repository.UserTopicRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProgressServiceImpl implements ProgressService {

    private final UserRepository userRepository;
    private final UserTopicRepository userTopicRepository;
    private final LearningSessionRepository sessionRepository;
    private final StreakLogRepository streakLogRepository;
    private final StreakFreezeRepository streakFreezeRepository;

    @Override
    public ProgressResponse getProgress(Long userId) {
        User user = findUserById(userId);

        // Формула из контекста: XP_needed(n) = 100 * n^2
        int nextLevelXp = 100 * (user.getLevel() + 1) * (user.getLevel() + 1);
        int xpToNext = nextLevelXp - user.getXpTotal();

        List<TopicProgress> topics = userTopicRepository.findByUserId(userId)
                .stream()
                .map(ut -> new TopicProgress(
                        ut.getTopic().getId(),
                        ut.getTopic().getName(),
                        ut.getProgressPercent(),
                        ut.getXpEarned()
                ))
                .collect(Collectors.toList());

        log.info("getProgress: userId={}, level={}, xpTotal={}, xpToNext={}, topics={}",
                userId, user.getLevel(), user.getXpTotal(), xpToNext, topics.size());

        return new ProgressResponse(
                user.getLevel(),
                user.getXpTotal(),
                xpToNext,
                user.getStreakDays(),
                topics
        );
    }

    @Override
    public List<WeeklyDay> getWeekly(Long userId) {
        LocalDate today = LocalDate.now();
        LocalDate weekAgo = today.minusDays(6);

        List<LearningSession> sessions =
                sessionRepository.findByUserIdAndSessionDateBetween(userId, weekAgo, today);

        // Сгруппировать сессии по дате
        Map<LocalDate, List<LearningSession>> byDate = sessions.stream()
                .collect(Collectors.groupingBy(LearningSession::getSessionDate));

        // Построить ровно 7 элементов — от weekAgo до today включительно
        List<WeeklyDay> result = new ArrayList<>(7);
        for (int i = 0; i < 7; i++) {
            LocalDate date = weekAgo.plusDays(i);
            List<LearningSession> daySessions = byDate.getOrDefault(date, List.of());

            int durationMinutes = daySessions.stream()
                    .mapToInt(LearningSession::getDurationSeconds)
                    .sum() / 60;

            int xpGained = daySessions.stream()
                    .mapToInt(LearningSession::getXpGained)
                    .sum();

            int sessionsCount = daySessions.size();

            result.add(new WeeklyDay(date.toString(), durationMinutes, xpGained, sessionsCount));
        }

        log.info("getWeekly: userId={}, период={} — {}", userId, weekAgo, today);
        return result;
    }

    @Override
    public StreakResponse getStreak(Long userId) {
        User user = findUserById(userId);

        List<StreakDayInfo> streakLog = streakLogRepository
                .findTop7ByUserIdOrderByLogDateDesc(userId)
                .stream()
                .map(this::toStreakDayInfo)
                .collect(Collectors.toList());

        log.info("getStreak: userId={}, currentStreak={}, logSize={}",
                userId, user.getStreakDays(), streakLog.size());

        return new StreakResponse(user.getStreakDays(), streakLog);
    }

    @Override
    public FreezeResponse getFreeze(Long userId) {
        List<StreakFreeze> all = streakFreezeRepository.findByUserId(userId);
        int used      = (int) all.stream().filter(f -> f.getUsedAt() != null).count();
        int available = (int) all.stream().filter(f -> f.getUsedAt() == null).count();
        log.info("getFreeze: userId={}, available={}, used={}", userId, available, used);
        return new FreezeResponse(available, used);
    }

    @Override
    public AnalyticsResponse getAnalytics(Long userId) {
        List<LearningSession> allSessions =
                sessionRepository.findByUserIdOrderByCreatedAtDesc(userId);

        int totalSessions = allSessions.size();
        int totalSeconds  = allSessions.stream().mapToInt(LearningSession::getDurationSeconds).sum();
        int totalMinutes  = totalSeconds / 60;
        int totalXpEarned = allSessions.stream().mapToInt(LearningSession::getXpGained).sum();
        int avgSessionMinutes = totalSessions > 0 ? totalMinutes / totalSessions : 0;

        // Самая изучаемая тема (по кол-ву сессий)
        String topTopicName = allSessions.stream()
                .filter(s -> s.getTopic() != null)
                .collect(Collectors.groupingBy(
                        s -> s.getTopic().getName(),
                        Collectors.counting()))
                .entrySet().stream()
                .max(Comparator.comparingLong(Map.Entry::getValue))
                .map(Map.Entry::getKey)
                .orElse(null);

        List<WeeklyDay> weekly = getWeekly(userId);

        // --- bestDayOfWeek ---
        LocalDate today = LocalDate.now();
        LocalDate monthAgo = today.minusDays(29);
        List<LearningSession> recentSessions =
                sessionRepository.findByUserIdAndSessionDateBetween(userId, monthAgo, today);

        Map<DayOfWeek, Integer> xpByDay = new EnumMap<>(DayOfWeek.class);
        for (LearningSession s : recentSessions) {
            xpByDay.merge(s.getSessionDate().getDayOfWeek(), s.getXpGained(), Integer::sum);
        }
        String bestDayOfWeek = xpByDay.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(e -> russianDayOfWeek(e.getKey()))
                .orElse(null);

        // --- currentWeekXp ---
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        int currentWeekXp = sessionRepository
                .findByUserIdAndSessionDateBetween(userId, monday, today)
                .stream().mapToInt(LearningSession::getXpGained).sum();

        // --- previousWeekXp ---
        LocalDate prevMonday = monday.minusWeeks(1);
        LocalDate prevSunday = monday.minusDays(1);
        int previousWeekXp = sessionRepository
                .findByUserIdAndSessionDateBetween(userId, prevMonday, prevSunday)
                .stream().mapToInt(LearningSession::getXpGained).sum();

        // --- topicStats ---
        Map<Long, List<LearningSession>> byTopic = allSessions.stream()
                .filter(s -> s.getTopic() != null)
                .collect(Collectors.groupingBy(s -> s.getTopic().getId()));

        List<TopicTimeStats> topicStats = userTopicRepository.findByUserId(userId)
                .stream()
                .map(ut -> {
                    List<LearningSession> ts =
                            byTopic.getOrDefault(ut.getTopic().getId(), List.of());
                    int minutes = ts.stream()
                            .mapToInt(LearningSession::getDurationSeconds).sum() / 60;
                    return new TopicTimeStats(
                            ut.getTopic().getId(), ut.getTopic().getName(), minutes);
                })
                .collect(Collectors.toList());

        log.info("getAnalytics: userId={}, sessions={}, totalMin={}, xp={}, topTopic={}, bestDay={}",
                userId, totalSessions, totalMinutes, totalXpEarned, topTopicName, bestDayOfWeek);

        return new AnalyticsResponse(
                totalSessions,
                totalMinutes,
                totalXpEarned,
                avgSessionMinutes,
                topTopicName,
                weekly,
                bestDayOfWeek,
                currentWeekXp,
                previousWeekXp,
                topicStats
        );
    }

    // ── Приватные хелперы ────────────────────────────────────────────────────

    private String russianDayOfWeek(DayOfWeek dow) {
        return switch (dow) {
            case MONDAY    -> "Понедельник";
            case TUESDAY   -> "Вторник";
            case WEDNESDAY -> "Среда";
            case THURSDAY  -> "Четверг";
            case FRIDAY    -> "Пятница";
            case SATURDAY  -> "Суббота";
            case SUNDAY    -> "Воскресенье";
        };
    }

    private User findUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Пользователь не найден"));
    }

    private StreakDayInfo toStreakDayInfo(StreakLog streak) {
        return new StreakDayInfo(
                streak.getLogDate().toString(),
                streak.getSessionsCount() > 0,
                streak.getSessionsCount(),
                streak.getXpGained()
        );
    }
}

