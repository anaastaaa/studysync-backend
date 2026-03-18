package com.studysync.service;

import com.studysync.dto.SessionItem;
import com.studysync.dto.SessionRequest;
import com.studysync.dto.SessionResponse;
import com.studysync.entity.LearningSession;
import com.studysync.entity.Topic;
import com.studysync.entity.User;
import com.studysync.repository.LearningSessionRepository;
import com.studysync.repository.SavedContentRepository;
import com.studysync.repository.TopicRepository;
import com.studysync.repository.UserRepository;
import com.studysync.repository.UserTopicRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SessionServiceImpl implements SessionService {

    private final LearningSessionRepository sessionRepository;
    private final UserRepository userRepository;
    private final TopicRepository topicRepository;
    private final StreakService streakService;
    private final UserTopicRepository userTopicRepository;
    private final SavedContentRepository savedRepository;

    @Override
    @Transactional
    public SessionResponse createSession(SessionRequest request, Long userId) {
        // 1. Загрузить User и Topic
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Пользователь не найден"));

        Topic topic = topicRepository.findById(request.topicId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Тема не найдена: id=" + request.topicId()));

        // 2. Посчитать базовый XP за длительность сессии
        int baseXp = calculateXp(request.durationSeconds());

        // 3. Обновить стрик и применить множитель
        int newStreak = streakService.updateStreak(userId);
        double multiplier = calculateMultiplier(newStreak);
        int sessionXp = (int) Math.round(baseXp * multiplier);
        int streakBonus = Math.min(newStreak, 7) * 15;
        int totalXp = sessionXp + streakBonus;

        // 4. Сохранить LearningSession (xpGained = sessionXp без streakBonus)
        LearningSession session = LearningSession.builder()
                .user(user)
                .topic(topic)
                .durationSeconds(request.durationSeconds())
                .xpGained(sessionXp)
                .sessionDate(LocalDate.now())
                .build();
        sessionRepository.save(session);

        // 4b. Обновить составной прогресс UserTopic (если тема добавлена пользователем)
        userTopicRepository.findByUserIdAndTopicId(userId, request.topicId())
                .ifPresent(ut -> {
                    ut.setTotalStudySeconds(
                            (ut.getTotalStudySeconds() != null ? ut.getTotalStudySeconds() : 0)
                            + request.durationSeconds());
                    long total     = savedRepository.countByUserIdAndTopicId(userId, request.topicId());
                    long completed = savedRepository.countByUserIdAndTopicIdAndIsCompletedTrue(userId, request.topicId());
                    float progress = total > 0 ? (completed / (float) total) * 100f : 0f;
                    ut.setProgressPercent(progress);
                    userTopicRepository.save(ut);
                    log.info("createSession: UserTopic progress updated userId={}, topicId={}, " +
                                    "totalStudySeconds={}, completed={}/{}, progress={}%",
                            userId, request.topicId(), ut.getTotalStudySeconds(),
                            completed, total, ut.getProgressPercent());
                });

        // 5. Посчитать новый уровень
        int oldLevel = user.getLevel();
        int newTotalXp = user.getXpTotal() + totalXp;
        int newLevel = calculateLevel(newTotalXp);

        // 6. Атомарно обновить XP и уровень пользователя
        userRepository.updateXpAndLevel(userId, totalXp, newLevel);

        log.info("createSession: userId={}, topicId={}, duration={}s, " +
                        "baseXp={}, multiplier={}, sessionXp={}, streakBonus={}, totalXp={}, " +
                        "newTotalXp={}, level {}→{}",
                userId, request.topicId(), request.durationSeconds(),
                baseXp, multiplier, sessionXp, streakBonus, totalXp, newTotalXp, oldLevel, newLevel);

        // 7. Вернуть результат
        return new SessionResponse(
                session.getId(),
                totalXp,
                newTotalXp,
                newLevel,
                newLevel > oldLevel
        );
    }

    @Override
    @Transactional
    public void deleteSession(Long sessionId, Long userId) {
        LearningSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Сессия не найдена: id=" + sessionId));

        if (!session.getUser().getId().equals(userId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Нет доступа к сессии id=" + sessionId);
        }

        sessionRepository.delete(session);
        log.info("deleteSession: sessionId={} удалена пользователем userId={}", sessionId, userId);
    }

    @Override
    public List<SessionItem> getSessions(Long userId) {
        return sessionRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toSessionItem)
                .collect(Collectors.toList());
    }

    // ── Приватные хелперы ────────────────────────────────────────────────────

    /**
     * Базовый XP за длительность сессии.
     */
    private int calculateXp(int durationSeconds) {
        if (durationSeconds < 600)  return 5;   // < 10 мин
        if (durationSeconds < 1800) return 15;  // < 30 мин
        if (durationSeconds < 3600) return 25;  // < 60 мин
        return 40;                               // 60+ мин
    }

    /**
     * Множитель XP в зависимости от текущего стрика.
     */
    private double calculateMultiplier(int streakDays) {
        if (streakDays >= 7) return 1.5;
        if (streakDays >= 3) return 1.2;
        return 1.0;
    }

    /**
     * Формула уровня: XP_needed(n) = 100 × n²
     * Возвращает максимальный уровень, порог которого не превышает xpTotal.
     */
    private int calculateLevel(int xpTotal) {
        int level = 1;
        while (100 * (level + 1) * (level + 1) <= xpTotal) level++;
        return level;
    }

    private SessionItem toSessionItem(LearningSession session) {
        return new SessionItem(
                session.getId(),
                session.getTopic().getName(),
                session.getDurationSeconds(),
                session.getXpGained(),
                session.getSessionDate() != null ? session.getSessionDate().toString() : null
        );
    }
}

