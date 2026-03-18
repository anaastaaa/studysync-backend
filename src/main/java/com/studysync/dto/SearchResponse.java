package com.studysync.dto;

import java.util.List;

public record SearchResponse(
        List<String> tags,
        List<SearchResult> results
) {}

