package com.studysync.service;

import com.studysync.dto.SavedItem;
import com.studysync.dto.SavedRequest;
import com.studysync.dto.SessionResponse;
import com.studysync.entity.ContentType;
import com.studysync.entity.SavedContent;
import com.studysync.entity.User;
import com.studysync.repository.SavedContentRepository;
import com.studysync.repository.UserRepository;
import com.studysync.repository.UserTopicRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SavedServiceImpl implements SavedService {

    private final SavedContentRepository savedRepository;
    private final UserRepository userRepository;
    private final UserTopicRepository userTopicRepository;

    // ── getSaved ─────────────────────────────────────────────────────────────

    @Override
    public List<SavedItem> getSaved(Long userId, String type, String status, Long topicId) {
        // 1. Загрузить с фильтром по типу или без него
        List<SavedContent> items;
        if (type != null && !type.isBlank()) {
            ContentType contentType = parseContentType(type);
            items = savedRepository.findByUserIdAndContentTypeOrderBySavedAtDesc(userId, contentType);
        } else {
            items = savedRepository.findByUserIdOrderBySavedAtDesc(userId);
        }

        // 2. Фильтр по статусу
        if ("completed".equalsIgnoreCase(status)) {
            items = items.stream().filter(SavedContent::isCompleted).collect(Collectors.toList());
        } else if ("active".equalsIgnoreCase(status)) {
            items = items.stream().filter(c -> !c.isCompleted()).collect(Collectors.toList());
        }

        // 3. Фильтр по теме
        if (topicId != null) {
            items = items.stream()
                    .filter(c -> topicId.equals(c.getTopicId()))
                    .collect(Collectors.toList());
        }

        log.debug("getSaved: userId={}, type={}, status={}, topicId={}, found={}", userId, type, status, topicId, items.size());
        return items.stream().map(this::toSavedItem).collect(Collectors.toList());
    }

    // ── save ─────────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public SavedItem save(SavedRequest request, Long userId) {
        ContentType type = parseContentType(request.contentType());
        String externalId = resolveExternalId(request, type, userId);
        String sourceUrl = resolveSourceUrl(request, type);

        if (type == ContentType.CUSTOM_NOTE && (request.noteContent() == null || request.noteContent().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Для заметки требуется noteContent");
        }

        // Для заметок externalId всегда уникален (UUID), поэтому проверка дубля не нужна.
        if (type != ContentType.CUSTOM_NOTE && savedRepository.existsByUserIdAndExternalId(userId, externalId)) {
            log.warn("save: дубль — userId={}, externalId={}", userId, externalId);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Уже сохранено");
        }

        SavedContent content = SavedContent.builder()
                .user(userRepository.getReferenceById(userId))
                .contentType(type)
                .externalId(externalId)
                .title(request.title())
                .sourceUrl(sourceUrl)
                .thumbnailUrl(request.thumbnailUrl())
                .noteContent(request.noteContent())
                .topicId(request.topicId())
                .build();

        content = savedRepository.save(content);
        log.info("save: userId={}, externalId={}, type={}", userId, externalId, type.name());

        userTopicRepository.findByUserIdAndTopicId(userId, request.topicId())
                .ifPresent(ut -> {
                    ut.setXpEarned(ut.getXpEarned() + 5);
                    userTopicRepository.save(ut);
                });

        return toSavedItem(content);
    }

    // ── complete ─────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public SessionResponse complete(Long id, Long userId) {
        // 1. Найти и проверить владельца
        SavedContent content = findAndCheckOwner(id, userId);

        // 2. Отметить как завершённый
        content.setCompleted(true);
        savedRepository.save(content);

        // 3. Обновить прогресс темы: завершённые / всего * 100
        if (content.getTopicId() != null) {
            long topicId = content.getTopicId();
            long total     = savedRepository.countByUserIdAndTopicId(userId, topicId);
            long completed = savedRepository.countByUserIdAndTopicIdAndIsCompletedTrue(userId, topicId);

            userTopicRepository.findByUserIdAndTopicId(userId, topicId)
                    .ifPresent(ut -> {
                        float materialPart = total > 0 ? (completed / (float) total) : 0f;
                        ut.setProgressPercent(materialPart * 100f);
                        ut.setXpEarned(ut.getXpEarned() + 10);
                        userTopicRepository.save(ut);
                        log.info("complete: updated topic progress topicId={}, completed={}/{}, progress={}%",
                                topicId, completed, total, ut.getProgressPercent());
                    });
        }

        // 4. Начислить +10 XP
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Пользователь не найден"));

        int newXp = user.getXpTotal() + 10;
        int newLevel = calculateLevel(newXp);
        userRepository.updateXpAndLevel(userId, 10, newLevel);

        log.info("complete: userId={}, savedId={}, newXp={}, newLevel={}", userId, id, newXp, newLevel);

        // 4. Вернуть результат
        return new SessionResponse(null, 10, newXp, newLevel, newLevel > user.getLevel());
    }

    // ── delete ────────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public void delete(Long id, Long userId) {
        SavedContent content = findAndCheckOwner(id, userId);
        savedRepository.delete(content);

        // Пересчитать прогресс темы после удаления материала
        if (content.getTopicId() != null) {
            long topicId = content.getTopicId();
            long total     = savedRepository.countByUserIdAndTopicId(userId, topicId);
            long completed = savedRepository.countByUserIdAndTopicIdAndIsCompletedTrue(userId, topicId);

            userTopicRepository.findByUserIdAndTopicId(userId, topicId)
                    .ifPresent(ut -> {
                        float materialPart = total > 0 ? (completed / (float) total) : 0f;
                        ut.setProgressPercent(materialPart * 100f);
                        userTopicRepository.save(ut);
                        log.info("delete: updated topic progress topicId={}, completed={}/{}, progress={}%",
                                topicId, completed, total, ut.getProgressPercent());
                    });
        }

        log.info("delete: userId={}, savedId={}", userId, id);
    }

    // ── Приватные хелперы ────────────────────────────────────────────────────

    /**
     * Загружает SavedContent и проверяет, что владелец совпадает с userId.
     * 404 — не найден, 403 — чужой материал.
     */
    private SavedContent findAndCheckOwner(Long id, Long userId) {
        SavedContent content = savedRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Материал не найден: id=" + id));
        if (!content.getUser().getId().equals(userId)) {
            log.warn("findAndCheckOwner: попытка доступа к чужому материалу — id={}, userId={}", id, userId);
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Доступ запрещён");
        }
        return content;
    }

    /**
     * Формула уровня: XP_needed(n) = 100 × n²
     * Возвращает максимальный уровень, порог которого не превышает xpTotal.
     */
    private int calculateLevel(int xpTotal) {
        int level = 1;
        while (100 * (level + 1) * (level + 1) <= xpTotal) level++;
        return level;
    }

    /**
     * Парсит строку типа контента в {@link ContentType}.
     * Бросает 400, если значение не распознано.
     */
    private ContentType parseContentType(String type) {
        try {
            return ContentType.valueOf(type.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Неизвестный тип контента: " + type);
        }
    }

    private String resolveExternalId(SavedRequest request, ContentType type, Long userId) {
        if (type == ContentType.CUSTOM_NOTE) {
            return UUID.randomUUID().toString();
        }

        if (type == ContentType.CUSTOM_YOUTUBE) {
            if (request.sourceUrl() == null || request.sourceUrl().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Для CUSTOM_YOUTUBE требуется sourceUrl");
            }
            return extractYoutubeVideoId(request.sourceUrl());
        }

        if (type == ContentType.CUSTOM_URL) {
            if (request.sourceUrl() == null || request.sourceUrl().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Для CUSTOM_URL требуется sourceUrl");
            }
            return request.sourceUrl();
        }

        if (request.externalId() == null || request.externalId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Для этого типа контента требуется externalId");
        }
        return request.externalId();
    }

    private String resolveSourceUrl(SavedRequest request, ContentType type) {
        if (type == ContentType.CUSTOM_NOTE) {
            return null;
        }

        String sourceUrl = request.sourceUrl();
        if (sourceUrl == null || sourceUrl.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Для этого типа контента требуется sourceUrl");
        }

        if ((type == ContentType.CUSTOM_URL || type == ContentType.CUSTOM_YOUTUBE)
                && !(sourceUrl.startsWith("http://") || sourceUrl.startsWith("https://"))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ссылка должна начинаться с http:// или https://");
        }

        return sourceUrl;
    }

    private String extractYoutubeVideoId(String url) {
        String lowered = url.toLowerCase();
        if (!lowered.contains("youtube.com") && !lowered.contains("youtu.be")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Не является корректной YouTube-ссылкой");
        }

        if (lowered.contains("youtu.be/")) {
            String value = url.substring(lowered.indexOf("youtu.be/") + "youtu.be/".length());
            value = value.split("[?&]", 2)[0];
            if (!value.isBlank()) {
                return value;
            }
        }

        if (lowered.contains("youtube.com/watch")) {
            int queryIndex = url.indexOf('?');
            if (queryIndex >= 0 && queryIndex < url.length() - 1) {
                String query = url.substring(queryIndex + 1);
                for (String pair : query.split("&")) {
                    if (pair.startsWith("v=")) {
                        String value = pair.substring(2);
                        if (!value.isBlank()) {
                            return value;
                        }
                    }
                }
            }
        }

        if (lowered.contains("/shorts/")) {
            String value = url.substring(lowered.indexOf("/shorts/") + "/shorts/".length());
            value = value.split("[?&/]", 2)[0];
            if (!value.isBlank()) {
                return value;
            }
        }

        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Не удалось извлечь videoId");
    }

    private SavedItem toSavedItem(SavedContent content) {
        return new SavedItem(
                content.getId(),
                content.getContentType() != null ? content.getContentType().name() : null,
                content.getTitle(),
                content.getSourceUrl(),
                content.getThumbnailUrl(),
                content.isCompleted(),
                content.getSavedAt() != null ? content.getSavedAt().toString() : null,
                content.getTopicId(),
                null,
                content.getNoteContent()
        );
    }
}

