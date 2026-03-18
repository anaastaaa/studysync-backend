package com.studysync.dto;

public record StreakDayInfo(
        String date,
        boolean active,
        int sessionsCount,
        int xpGained
) {}

