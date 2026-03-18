package com.studysync.controller;

import com.studysync.dto.SavedItem;
import com.studysync.dto.SavedRequest;
import com.studysync.dto.SessionResponse;
import com.studysync.repository.UserRepository;
import com.studysync.service.SavedService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/saved")
@RequiredArgsConstructor
public class SavedController {

    private final SavedService savedService;
    private final UserRepository userRepository;

    // GET /api/saved?type=YOUTUBE&status=active&topicId=1
    @GetMapping
    public ResponseEntity<List<SavedItem>> list(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long topicId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        log.debug("GET /api/saved: userId={}, type={}, status={}, topicId={}", userId, type, status, topicId);
        return ResponseEntity.ok(savedService.getSaved(userId, type, status, topicId));
    }

    // POST /api/saved
    @PostMapping
    public ResponseEntity<SavedItem> save(
            @Valid @RequestBody SavedRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        log.info("POST /api/saved: userId={}, externalId={}, type={}",
                userId, request.externalId(), request.contentType());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(savedService.save(request, userId));
    }

    // PUT /api/saved/{id}/complete
    @PutMapping("/{id}/complete")
    public ResponseEntity<SessionResponse> complete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        log.info("PUT /api/saved/{}/complete: userId={}", id, userId);
        return ResponseEntity.ok(savedService.complete(id, userId));
    }

    // DELETE /api/saved/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        log.info("DELETE /api/saved/{}: userId={}", id, userId);
        savedService.delete(id, userId);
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

