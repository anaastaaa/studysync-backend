package com.studysync.service;

import com.studysync.dto.SavedItem;
import com.studysync.dto.SavedRequest;
import com.studysync.dto.SessionResponse;

import java.util.List;

public interface SavedService {
    List<SavedItem> getSaved(Long userId, String type, String status, Long topicId);
    SavedItem save(SavedRequest request, Long userId);
    SessionResponse complete(Long id, Long userId);
    void delete(Long id, Long userId);
}

