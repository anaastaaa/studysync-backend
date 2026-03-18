package com.studysync.dto;

public record SessionItem(
        Long id,
        String topicName,
        int durationSeconds,
        int xpGained,
        String sessionDate
) {}

