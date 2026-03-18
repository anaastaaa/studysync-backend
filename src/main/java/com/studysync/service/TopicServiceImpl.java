package com.studysync.service;

import com.studysync.dto.AddTopicRequest;
import com.studysync.dto.UserTopicResponse;
import com.studysync.entity.Topic;
import com.studysync.entity.UserTopic;
import com.studysync.repository.TopicRepository;
import com.studysync.repository.UserRepository;
import com.studysync.repository.UserTopicRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TopicServiceImpl implements TopicService {

    private final TopicRepository topicRepository;
    private final UserTopicRepository userTopicRepository;
    private final UserRepository userRepository;

    // ── getUserTopics ─────────────────────────────────────────────────────────

    @Override
    public List<UserTopicResponse> getUserTopics(Long userId) {
        List<UserTopic> userTopics = userTopicRepository.findByUserId(userId);
        log.debug("getUserTopics: userId={}, found={}", userId, userTopics.size());
        return userTopics.stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    // ── addTopic ──────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public UserTopicResponse addTopic(Long userId, AddTopicRequest request) {
        String slug = (request.slug() == null || request.slug().isBlank())
                ? generateSlug(request.name())
                : request.slug();

        log.info("addTopic: userId={}, slug={}", userId, slug);

        // 1. Найти или создать Topic по slug
        Topic topic = topicRepository.findBySlug(slug)
                .orElseGet(() -> {
                    Topic newTopic = new Topic();
                    newTopic.setName(request.name());
                    newTopic.setSlug(slug);
                    return topicRepository.save(newTopic);
                });

        // 2. Проверить что пара (userId, topicId) ещё не существует
        userTopicRepository.findByUserIdAndTopicId(userId, topic.getId())
                .ifPresent(existing -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Тема уже добавлена");
                });

        // 3. Создать UserTopic
        UserTopic ut = new UserTopic();
        ut.setUser(userRepository.getReferenceById(userId));
        ut.setTopic(topic);
        ut.setXpEarned(0);
        ut.setProgressPercent(0f);
        ut.setStartedAt(LocalDateTime.now());
        userTopicRepository.save(ut);

        log.info("addTopic: создана userTopic id={} для userId={}, topicId={}", ut.getId(), userId, topic.getId());

        // 4. Вернуть ответ
        return toResponse(ut);
    }

    private String generateSlug(String name) {
        String transliterated = transliterate(name);
        return transliterated.toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
    }

    private String transliterate(String input) {
        Map<Character, String> map = new LinkedHashMap<>();
        map.put('а', "a");
        map.put('б', "b");
        map.put('в', "v");
        map.put('г', "g");
        map.put('д', "d");
        map.put('е', "e");
        map.put('ё', "yo");
        map.put('ж', "zh");
        map.put('з', "z");
        map.put('и', "i");
        map.put('й', "y");
        map.put('к', "k");
        map.put('л', "l");
        map.put('м', "m");
        map.put('н', "n");
        map.put('о', "o");
        map.put('п', "p");
        map.put('р', "r");
        map.put('с', "s");
        map.put('т', "t");
        map.put('у', "u");
        map.put('ф', "f");
        map.put('х', "kh");
        map.put('ц', "ts");
        map.put('ч', "ch");
        map.put('ш', "sh");
        map.put('щ', "shch");
        map.put('ъ', "");
        map.put('ы', "y");
        map.put('ь', "");
        map.put('э', "e");
        map.put('ю', "yu");
        map.put('я', "ya");

        StringBuilder sb = new StringBuilder();
        for (char c : input.toLowerCase().toCharArray()) {
            sb.append(map.getOrDefault(c, String.valueOf(c)));
        }
        return sb.toString();
    }

    // ── deleteTopic ───────────────────────────────────────────────────────────

    @Override
    @Transactional
    public void deleteTopic(Long userId, Long userTopicId) {
        log.info("deleteTopic: userId={}, userTopicId={}", userId, userTopicId);

        UserTopic ut = userTopicRepository.findById(userTopicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Тема не найдена"));

        if (!ut.getUser().getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Нет доступа к этой теме");
        }

        userTopicRepository.delete(ut);
    }

    // ── маппер ───────────────────────────────────────────────────────────────

    private UserTopicResponse toResponse(UserTopic ut) {
        return new UserTopicResponse(
                ut.getId(),
                ut.getTopic().getId(),
                ut.getTopic().getName(),
                ut.getTopic().getSlug(),
                ut.getProgressPercent(),
                ut.getXpEarned(),
                ut.getStartedAt() != null ? ut.getStartedAt().toString() : null,
                ut.getTotalStudySeconds() != null
                        ? ut.getTotalStudySeconds() / 60
                        : 0
        );
    }
}

