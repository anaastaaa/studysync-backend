package com.studysync.service;

import com.studysync.entity.StreakFreeze;
import com.studysync.entity.StreakLog;
import com.studysync.entity.User;
import com.studysync.repository.LearningSessionRepository;
import com.studysync.repository.StreakFreezeRepository;
import com.studysync.repository.StreakLogRepository;
import com.studysync.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class StreakServiceImpl implements StreakService {

    private final UserRepository userRepository;
    private final StreakLogRepository streakLogRepository;
    private final LearningSessionRepository sessionRepository;
    private final StreakFreezeRepository streakFreezeRepository;

    @Override
    @Transactional
    public int updateStreak(Long userId) {
        LocalDate today = LocalDate.now();

        // Уже обновляли сегодня — ничего не делаем
        if (streakLogRepository.existsByUserIdAndLogDate(userId, today)) {
            return userRepository.findById(userId).map(User::getStreakDays).orElse(0);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Пользователь не найден"));

        boolean activeYesterday =
                streakLogRepository.existsByUserIdAndLogDate(userId, today.minusDays(1));

        int newStreak;
        if (activeYesterday) {
            // Обычное продолжение стрика
            newStreak = user.getStreakDays() + 1;
        } else if (user.getStreakDays() > 0) {
            // Пропустил день — пробуем заморозку
            List<StreakFreeze> available =
                    streakFreezeRepository.findByUserIdAndUsedAtIsNull(userId);
            if (!available.isEmpty()) {
                // Списываем одну заморозку (помечаем как использованную вчера)
                StreakFreeze freeze = available.get(0);
                freeze.setUsedAt(today.minusDays(1));
                streakFreezeRepository.save(freeze);
                newStreak = user.getStreakDays() + 1; // стрик продолжается
                log.info("updateStreak: заморозка применена для userId={}", userId);
            } else {
                newStreak = 1; // стрик сбрасывается
            }
        } else {
            newStreak = 1;
        }

        // Выдаём заморозку за каждые 7 дней стрика (макс 2 штуки всего)
        if (newStreak % 7 == 0) {
            long totalFreezes = streakFreezeRepository.countByUserId(userId);
            long usedFreezes = streakFreezeRepository.findByUserId(userId)
                    .stream().filter(f -> f.getUsedAt() != null).count();
            long availableFreezes = totalFreezes - usedFreezes;
            if (availableFreezes < 2) {
                streakFreezeRepository.save(StreakFreeze.builder()
                        .user(user).createdAt(today).build());
                log.info("updateStreak: выдана заморозка userId={}, streak={}", userId, newStreak);
            }
        }

        // XP за стрик: +15 XP × streak (макс 7 дней)
        int streakXp = Math.min(newStreak, 7) * 15;

        // Количество сессий за сегодня.
        // ВАЖНО: updateStreak вызывается из SessionService ДО persist новой сессии,
        // поэтому прибавляем +1, чтобы текущая создаваемая сессия учитывалась в логе.
        int sessionsToday = sessionRepository
                .findByUserIdAndSessionDateBetween(userId, today, today).size() + 1;

        // Сохранить StreakLog
        streakLogRepository.save(StreakLog.builder()
                .user(user)
                .logDate(today)
                .xpGained(streakXp)
                .sessionsCount(sessionsToday)
                .build());

        // Обновить поле streakDays у пользователя (атомарный UPDATE)
        userRepository.updateStreak(userId, newStreak, today);

        log.info("updateStreak: userId={}, newStreak={}, streakXp={}", userId, newStreak, streakXp);
        return newStreak;
    }
}
