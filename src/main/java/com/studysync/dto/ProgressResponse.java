package com.studysync.dto;

import java.util.List;

public record ProgressResponse(
        int level,
        int xpTotal,
        int xpToNextLevel,
        int streakDays,
        List<TopicProgress> topics
) {}

