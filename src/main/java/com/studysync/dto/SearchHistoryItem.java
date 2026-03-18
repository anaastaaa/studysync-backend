package com.studysync.dto;

import java.util.List;

public record SearchHistoryItem(
        Long id,
        String rawQuery,
        List<String> extractedTags,
        String searchedAt
) {}

