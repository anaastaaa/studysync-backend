package com.studysync.service;

import com.studysync.dto.AddTopicRequest;
import com.studysync.dto.UserTopicResponse;
import java.util.List;

public interface TopicService {

    List<UserTopicResponse> getUserTopics(Long userId);

    UserTopicResponse addTopic(Long userId, AddTopicRequest request);

    void deleteTopic(Long userId, Long userTopicId);
}

