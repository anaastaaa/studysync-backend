package com.studysync.service;

import com.studysync.dto.AnalyticsResponse;
import com.studysync.dto.FreezeResponse;
import com.studysync.dto.ProgressResponse;
import com.studysync.dto.StreakResponse;
import com.studysync.dto.WeeklyDay;

import java.util.List;

public interface ProgressService {
    ProgressResponse getProgress(Long userId);
    List<WeeklyDay> getWeekly(Long userId);
    StreakResponse getStreak(Long userId);
    FreezeResponse getFreeze(Long userId);
    AnalyticsResponse getAnalytics(Long userId);
}

