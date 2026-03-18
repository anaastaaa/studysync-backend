package com.studysync.controller;

import com.studysync.dto.SessionItem;
import com.studysync.dto.SessionRequest;
import com.studysync.dto.SessionResponse;
import com.studysync.repository.UserRepository;
import com.studysync.service.SessionService;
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
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class SessionController {

    private final SessionService sessionService;
    private final UserRepository userRepository;

    // POST /api/sessions
    @PostMapping
    public ResponseEntity<SessionResponse> create(
            @Valid @RequestBody SessionRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        log.info("POST /api/sessions: userId={}, topicId={}, duration={}s",
                userId, request.topicId(), request.durationSeconds());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(sessionService.createSession(request, userId));
    }

    // GET /api/sessions
    @GetMapping
    public ResponseEntity<List<SessionItem>> list(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        log.debug("GET /api/sessions: userId={}", userId);
        return ResponseEntity.ok(sessionService.getSessions(userId));
    }

    // DELETE /api/sessions/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        log.info("DELETE /api/sessions/{}: userId={}", id, userId);
        sessionService.deleteSession(id, userId);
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

