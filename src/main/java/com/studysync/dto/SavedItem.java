package com.studysync.dto;

public record SavedItem(
        Long id,
        String contentType,
        String title,
        String sourceUrl,
        String thumbnailUrl,
        boolean isCompleted,
        String savedAt,
        Long topicId,
        String topicName,
        String noteContent
) {}

