package com.studysync.controller;

import com.studysync.dto.AddTopicRequest;
import com.studysync.dto.UserTopicResponse;
import com.studysync.repository.UserRepository;
import com.studysync.service.TopicService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/topics")
@RequiredArgsConstructor
public class TopicController {

    private final TopicService topicService;
    private final UserRepository userRepository;

    // GET /api/topics/my — темы текущего пользователя
    @GetMapping("/my")
    public ResponseEntity<List<UserTopicResponse>> getMyTopics(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        log.debug("GET /api/topics/my: userId={}", userId);
        return ResponseEntity.ok(topicService.getUserTopics(userId));
    }

    // POST /api/topics/my — добавить тему
    @PostMapping("/my")
    public ResponseEntity<UserTopicResponse> addTopic(
            @Valid @RequestBody AddTopicRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        log.info("POST /api/topics/my: userId={}, slug={}", userId, request.slug());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(topicService.addTopic(userId, request));
    }

    // DELETE /api/topics/my/{id} — удалить тему
    @DeleteMapping("/my/{id}")
    public ResponseEntity<Void> deleteTopic(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        log.info("DELETE /api/topics/my/{}: userId={}", id, userId);
        topicService.deleteTopic(userId, id);
        return ResponseEntity.noContent().build();
    }

    // ── Вспомогательный метод ────────────────────────────────────────────────

    private Long getUserId(UserDetails userDetails) {
        return userRepository
                .findByEmail(userDetails.getUsername())
                .orElseThrow()
                .getId();
    }
}

