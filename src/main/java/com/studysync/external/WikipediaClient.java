package com.studysync.external;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studysync.dto.SearchResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.*;

@Component
@Slf4j
@RequiredArgsConstructor
public class WikipediaClient {

    private final WebClient wikipediaWebClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Two-step Wikipedia lookup:
     * 1) full-text search via Action API
     * 2) summary fetch for each found title
     */
    public List<SearchResult> getSummary(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return Collections.emptyList();
        }

        String query = String.join(" ", tags);

        try {
            // Step 1: full-text search by combined tags
            String searchResponse = wikipediaWebClient.get()
                    .uri(u -> u.path("/w/api.php")
                            .queryParam("action", "query")
                            .queryParam("list", "search")
                            .queryParam("srsearch", query)
                            .queryParam("format", "json")
                            .queryParam("srlimit", 3)
                            .build())
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            JsonNode root = objectMapper.readTree(searchResponse);
            JsonNode searchResults = root.path("query").path("search");

            if (!searchResults.isArray() || searchResults.isEmpty()) {
                log.warn("Wikipedia: no search results for query '{}'", query);
                return Collections.emptyList();
            }

            List<SearchResult> results = new ArrayList<>();

            // Step 2: fetch summary for every found title
            for (JsonNode item : searchResults) {
                String title = item.path("title").asText();
                if (title == null || title.isBlank()) {
                    continue;
                }

                String normalizedTitle = title.replace(" ", "_");
                String summaryResponse = wikipediaWebClient.get()
                        .uri(u -> u.path("/api/rest_v1/page/summary/{title}").build(normalizedTitle))
                        .retrieve()
                        .bodyToMono(String.class)
                        .block();

                JsonNode summaryRoot = objectMapper.readTree(summaryResponse);
                String extract = summaryRoot.path("extract").asText("");
                if (extract.isBlank()) {
                    continue;
                }

                results.add(new SearchResult(
                        "wikipedia",
                        summaryRoot.path("title").asText(title),
                        summaryRoot.path("content_urls").path("desktop").path("page").asText(
                                "https://en.wikipedia.org/wiki/" + normalizedTitle),
                        summaryRoot.path("thumbnail").path("source").asText(""),
                        trimDescription(extract),
                        "Wikipedia"
                ));
            }

            return results;

        } catch (Exception e) {
            log.warn("Wikipedia API error for query '{}': {}", query, e.getMessage());
            return Collections.emptyList();
        }
    }

    private String trimDescription(String extract) {
        return extract.length() > 300 ? extract.substring(0, 300) + "..." : extract;
    }
}