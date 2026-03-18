package com.studysync.service;

import com.studysync.dto.SessionItem;
import com.studysync.dto.SessionRequest;
import com.studysync.dto.SessionResponse;

import java.util.List;

public interface SessionService {
    SessionResponse createSession(SessionRequest request, Long userId);
    List<SessionItem> getSessions(Long userId);
    void deleteSession(Long sessionId, Long userId);
}

