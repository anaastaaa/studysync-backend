package com.studysync.controller;

import com.studysync.dto.AnalyticsResponse;
import com.studysync.dto.FreezeResponse;
import com.studysync.dto.ProgressResponse;
import com.studysync.dto.StreakResponse;
import com.studysync.dto.WeeklyDay;
import com.studysync.repository.UserRepository;
import com.studysync.service.ProgressService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/progress")
@RequiredArgsConstructor
public class ProgressController {

    private final ProgressService progressService;
    private final UserRepository userRepository;

    // GET /api/progress
    @GetMapping
    public ResponseEntity<ProgressResponse> getProgress(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        log.debug("GET /api/progress: userId={}", userId);
        return ResponseEntity.ok(progressService.getProgress(userId));
    }

    // GET /api/progress/weekly
    @GetMapping("/weekly")
    public ResponseEntity<List<WeeklyDay>> getWeekly(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        log.debug("GET /api/progress/weekly: userId={}", userId);
        return ResponseEntity.ok(progressService.getWeekly(userId));
    }

    // GET /api/progress/streak
    @GetMapping("/streak")
    public ResponseEntity<StreakResponse> getStreak(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        log.debug("GET /api/progress/streak: userId={}", userId);
        return ResponseEntity.ok(progressService.getStreak(userId));
    }

    // GET /api/progress/freeze
    @GetMapping("/freeze")
    public ResponseEntity<FreezeResponse> getFreeze(
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        log.debug("GET /api/progress/freeze: userId={}", userId);
        return ResponseEntity.ok(progressService.getFreeze(userId));
    }

    // GET /api/progress/analytics
    @GetMapping("/analytics")
    public ResponseEntity<AnalyticsResponse> getAnalytics(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(progressService.getAnalytics(getUserId(userDetails)));
    }

    // ── Вспомогательный метод ────────────────────────────────────────────────

    private Long getUserId(UserDetails userDetails) {
        return userRepository
                .findByEmail(userDetails.getUsername())
                .orElseThrow()
                .getId();
    }
}

