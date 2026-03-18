package com.studysync.dto;

public record WeeklyDay(
        String date,
        int durationMinutes,
        int xpGained,
        int sessionsCount
) {}

