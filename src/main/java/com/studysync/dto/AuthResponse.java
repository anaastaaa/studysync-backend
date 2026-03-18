package com.studysync.dto;

public record AuthResponse(
        String token,
        Long id,
        String username,
        String email,
        int level,
        int xpTotal,
        int streakDays
) {}

