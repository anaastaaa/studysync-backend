package com.studysync.external;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studysync.dto.SearchResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Component
@Slf4j
@RequiredArgsConstructor
public class YoutubeClient {

    private final WebClient youtubeWebClient;

    @Value("${youtube.api.key}")
    private String apiKey;

    public List<SearchResult> search(List<String> tags) {
        try {
            String query = String.join(" ", tags);
            String response = youtubeWebClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/youtube/v3/search")
                            .queryParam("q", query)
                            .queryParam("type", "video")
                            .queryParam("maxResults", 5)
                            .queryParam("part", "snippet")
                            .queryParam("key", apiKey)
                            .build())
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(response);
            List<SearchResult> results = new ArrayList<>();

            for (JsonNode item : root.path("items")) {
                JsonNode snippet = item.path("snippet");
                String videoId = item.path("id").path("videoId").asText();
                if (videoId.isEmpty() || videoId.equals("null")) {
                    continue;
                }
                results.add(new SearchResult(
                        "youtube",
                        snippet.path("title").asText(),
                        "https://youtube.com/watch?v=" + videoId,
                        snippet.path("thumbnails").path("default").path("url").asText(),
                        snippet.path("description").asText(),
                        snippet.path("channelTitle").asText()
                ));
            }

            return results;
        } catch (Exception e) {
            log.warn("YouTube API error: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
}

