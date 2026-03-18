package com.studysync.external;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studysync.dto.SearchResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.*;

@Component
@Slf4j
public class DevToClient {

    private final WebClient devToWebClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public DevToClient(@Qualifier("devToWebClient") WebClient devToWebClient) {
        this.devToWebClient = devToWebClient;
    }

    public List<SearchResult> search(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return Collections.emptyList();
        }

        try {
            String firstTag = tags.get(0);
            List<SearchResult> firstTagResults = searchByTag(firstTag);
            if (!firstTagResults.isEmpty()) {
                return firstTagResults;
            }

            if (tags.size() > 1) {
                String secondTag = tags.get(1);
                return searchByTag(secondTag);
            }

            return Collections.emptyList();
        } catch (Exception e) {
            log.warn("DEV.to API error: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private List<SearchResult> searchByTag(String tag) throws Exception {
        if (tag == null || tag.isBlank()) {
            return Collections.emptyList();
        }

        String response = devToWebClient.get()
                .uri(u -> u.path("/api/articles")
                        .queryParam("tag", tag)
                        .queryParam("per_page", 3)
                        .build())
                .retrieve()
                .bodyToMono(String.class)
                .block();

        JsonNode root = objectMapper.readTree(response == null ? "[]" : response);
        if (!root.isArray() || root.isEmpty()) {
            return Collections.emptyList();
        }

        List<SearchResult> results = new ArrayList<>();
        for (JsonNode article : root) {
            String title = article.path("title").asText("").trim();
            String url = article.path("url").asText("").trim();
            if (title.isEmpty() || url.isEmpty()) {
                continue;
            }

            String thumbnail = article.path("social_image").asText("");
            String description = article.path("description").asText("");
            String shortDescription = description.length() > 300
                    ? description.substring(0, 300) + "..."
                    : description;

            results.add(new SearchResult(
                    "article",
                    title,
                    url,
                    thumbnail,
                    shortDescription,
                    "DEV.to"
            ));
        }
        return results;
    }
}
