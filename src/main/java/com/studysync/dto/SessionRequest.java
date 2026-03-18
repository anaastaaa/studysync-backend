package com.studysync.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record SessionRequest(
        @NotNull Long topicId,
        @Min(1) int durationSeconds
) {}

