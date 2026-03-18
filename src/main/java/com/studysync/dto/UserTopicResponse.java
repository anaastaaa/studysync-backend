package com.studysync.dto;

public record UserTopicResponse(
        Long id,
        Long topicId,
        String name,
        String slug,
        Float progressPercent,
        Integer xpEarned,
        String startedAt,
        Integer totalStudyMinutes
) {}

