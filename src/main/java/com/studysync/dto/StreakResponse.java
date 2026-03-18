package com.studysync.dto;

import java.util.List;

public record StreakResponse(
        int currentStreak,
        List<StreakDayInfo> log
) {}

