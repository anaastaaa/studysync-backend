package com.studysync.dto;

import java.util.List;

public record AnalyticsResponse(
        int totalSessions,
        int totalMinutes,
        int totalXpEarned,
        int avgSessionMinutes,
        String topTopicName,
        List<WeeklyDay> weekly,
        String bestDayOfWeek,
        int currentWeekXp,
        int previousWeekXp,
        List<TopicTimeStats> topicStats
) {}

