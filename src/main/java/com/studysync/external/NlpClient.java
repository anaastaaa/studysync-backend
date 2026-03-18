package com.studysync.external;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@Slf4j
public class NlpClient {

    private static final Set<String> RU_STOPWORDS = Set.of(
            "как", "для", "что", "это", "при", "его", "она", "они",
            "или", "есть", "был", "про", "все", "так", "уже", "где",
            "над", "под", "без", "между", "через", "после", "перед"
    );

    private static final Set<String> EN_STOPWORDS = Set.of(
            "the", "and", "for", "how", "what", "with", "from", "that",
            "this", "are", "was", "were", "but", "not", "have", "has"
    );

    public List<String> extractTags(String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }

        boolean isCyrillic = query.matches(".*[а-яА-ЯёЁ].*");
        Set<String> stopwords = isCyrillic ? RU_STOPWORDS : EN_STOPWORDS;

        return Arrays.stream(query.trim().split("\\s+"))
                .filter(w -> w.length() > 2)
                .map(String::toLowerCase)
                .filter(w -> !stopwords.contains(w))
                .collect(Collectors.toList());
    }
}
