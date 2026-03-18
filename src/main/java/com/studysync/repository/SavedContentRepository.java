package com.studysync.repository;

import com.studysync.entity.ContentType;
import com.studysync.entity.SavedContent;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface SavedContentRepository extends JpaRepository<SavedContent, Long> {

    // Все сохранённые материалы пользователя
    List<SavedContent> findByUserIdOrderBySavedAtDesc(Long userId);

    // Фильтр по типу источника (YOUTUBE / EDX / WIKIPEDIA)
    List<SavedContent> findByUserIdAndContentTypeOrderBySavedAtDesc(
            Long userId, ContentType contentType);

    // Проверка — не сохранён ли уже этот материал
    boolean existsByUserIdAndExternalId(Long userId, String externalId);

    // Количество сохранённых материалов пользователя для конкретной темы
    @Query("SELECT COUNT(s) FROM SavedContent s WHERE s.user.id = :userId AND s.topicId = :topicId")
    long countByUserIdAndTopicId(@Param("userId") Long userId, @Param("topicId") Long topicId);

    // Количество завершённых материалов пользователя для конкретной темы.
    // Суффикс True (без параметра) — Spring Data «True» keyword; явный @Query исключает
    // неоднозначность имени поля isCompleted (Lombok генерирует setCompleted(),
    // из-за чего JavaBeans-имя свойства «completed», а не «isCompleted»).
    @Query("SELECT COUNT(s) FROM SavedContent s WHERE s.user.id = :userId AND s.topicId = :topicId AND s.isCompleted = true")
    long countByUserIdAndTopicIdAndIsCompletedTrue(
            @Param("userId") Long userId,
            @Param("topicId") Long topicId);
}

