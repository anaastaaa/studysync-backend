package com.studysync.repository;

import com.studysync.entity.UserTopic;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface UserTopicRepository extends JpaRepository<UserTopic, Long> {

    // Все темы пользователя — JOIN FETCH topic, чтобы не было N+1 запросов
    @EntityGraph(attributePaths = {"topic"})
    List<UserTopic> findByUserId(Long userId);

    // Поиск пары (userId, topicId) — явный JPQL, чтобы навигация через @ManyToOne была однозначна
    @Query("SELECT ut FROM UserTopic ut WHERE ut.user.id = :userId AND ut.topic.id = :topicId")
    Optional<UserTopic> findByUserIdAndTopicId(
            @Param("userId") Long userId,
            @Param("topicId") Long topicId);
}

