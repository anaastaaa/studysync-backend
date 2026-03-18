package com.studysync.dto;

public record SessionResponse(
        Long sessionId,
        int xpGained,
        int newTotalXp,
        int newLevel,
        boolean leveledUp
) {}

