package com.studysync.dto;

public record TopicProgress(
        Long topicId,
        String name,
        float progressPercent,
        int xpEarned
) {}

