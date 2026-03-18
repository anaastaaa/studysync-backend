package com.studysync.repository;

import com.studysync.entity.StreakFreeze;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StreakFreezeRepository extends JpaRepository<StreakFreeze, Long> {

    // Все заморозки пользователя
    List<StreakFreeze> findByUserId(Long userId);

    // Неиспользованные заморозки
    List<StreakFreeze> findByUserIdAndUsedAtIsNull(Long userId);

    // Количество всех заморозок пользователя (для лимита)
    long countByUserId(Long userId);
}

