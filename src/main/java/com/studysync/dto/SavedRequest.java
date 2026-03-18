package com.studysync.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SavedRequest(
        @NotBlank String contentType,
        String externalId,
        @NotBlank String title,
        String sourceUrl,
        String thumbnailUrl,
        @NotNull Long topicId,
        String noteContent
) {}

