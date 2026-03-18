package com.studysync.repository;

import com.studysync.entity.SearchHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SearchHistoryRepository extends JpaRepository<SearchHistory, Long> {

    // Последние 20 запросов пользователя (для GET /search/history)
    List<SearchHistory> findTop20ByUserIdOrderBySearchedAtDesc(Long userId);
}

