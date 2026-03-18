package com.studysync.dto;

import jakarta.validation.constraints.NotBlank;

public record AddTopicRequest(
        @NotBlank String name,
        String slug
) {}
