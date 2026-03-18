package com.studysync.controller;

import com.studysync.dto.SearchHistoryItem;
import com.studysync.dto.SearchResponse;
import com.studysync.entity.Topic;
import com.studysync.repository.TopicRepository;
import com.studysync.repository.UserRepository;
import com.studysync.service.SearchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;
    private final UserRepository userRepository;
    private final TopicRepository topicRepository;

    // GET /api/search?q=веб-дизайн
    @GetMapping("/search")
    public ResponseEntity<SearchResponse> search(
            @RequestParam String q,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        log.info("GET /search: userId={}, q='{}'", userId, q);
        return ResponseEntity.ok(searchService.search(q, userId));
    }

    // GET /api/search/history
    @GetMapping("/search/history")
    public ResponseEntity<List<SearchHistoryItem>> history(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        log.debug("GET /search/history: userId={}", userId);
        return ResponseEntity.ok(searchService.getHistory(userId));
    }

    // GET /api/topics
    @GetMapping("/topics")
    public ResponseEntity<List<Topic>> topics() {
        return ResponseEntity.ok(topicRepository.findAllByOrderByNameAsc());
    }

    // ── Вспомогательный метод ────────────────────────────────────────────────

    private Long getUserId(UserDetails userDetails) {
        return userRepository
                .findByEmail(userDetails.getUsername())
                .orElseThrow()
                .getId();
    }
}

