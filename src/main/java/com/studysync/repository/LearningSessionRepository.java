package com.studysync.repository;

import com.studysync.entity.LearningSession;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface LearningSessionRepository extends JpaRepository<LearningSession, Long> {

    // История сессий пользователя (для GET /sessions) — JOIN FETCH topic для topicName
    @EntityGraph(attributePaths = {"topic"})
    List<LearningSession> findByUserIdOrderByCreatedAtDesc(Long userId);

    // Недельная / месячная статистика — JOIN FETCH topic для groupBy topic name
    @EntityGraph(attributePaths = {"topic"})
    List<LearningSession> findByUserIdAndSessionDateBetween(
            Long userId, LocalDate from, LocalDate to);

    // Сумма XP за период — без загрузки всех сессий в память
    @Query("SELECT COALESCE(SUM(s.xpGained), 0) FROM LearningSession s " +
           "WHERE s.user.id = :userId AND s.sessionDate = :date")
    int sumXpByUserAndDate(@Param("userId") Long userId,
                           @Param("date") LocalDate date);
}

