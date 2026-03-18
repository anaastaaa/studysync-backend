package com.studysync.repository;

import com.studysync.entity.StreakLog;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StreakLogRepository extends JpaRepository<StreakLog, Long> {

    // Проверка — была ли запись за сегодня (чтобы не дублировать стрик)
    boolean existsByUserIdAndLogDate(Long userId, LocalDate date);

    // Последние 7 записей для отображения стрика на экране
    List<StreakLog> findTop7ByUserIdOrderByLogDateDesc(Long userId);
}

