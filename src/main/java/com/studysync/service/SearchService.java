package com.studysync.service;

import com.studysync.dto.SearchHistoryItem;
import com.studysync.dto.SearchResponse;

import java.util.List;

public interface SearchService {
    SearchResponse search(String query, Long userId);
    List<SearchHistoryItem> getHistory(Long userId);
}

