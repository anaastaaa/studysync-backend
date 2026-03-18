package com.studysync.service;

public interface StreakService {
    // Вызывается из SessionService после записи сессии.
    // Возвращает текущий (обновлённый) streak пользователя.
    int updateStreak(Long userId);
}

