package com.studysync.dto;

public record SearchResult(
        String type,
        String title,
        String url,
        String thumbnail,
        String description,
        String source
) {}

