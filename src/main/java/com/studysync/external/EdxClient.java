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
public class EdxClient {

    private final WebClient edxWebClient;

    @Value("${google.books.api.key:}")
    private String apiKey;

    public List<SearchResult> search(List<String> tags) {
        try {
            String query = String.join(" ", tags);
            boolean isCyrillic = query.matches(".*[а-яА-ЯёЁ].*");

            String response = edxWebClient.get()
                    .uri(uriBuilder -> {
                        var builder = uriBuilder.path("/books/v1/volumes")
                                .queryParam("q", query)
                                .queryParam("maxResults", 3)
                                .queryParam("printType", "books");
                        if (isCyrillic) {
                            builder.queryParam("langRestrict", "ru");
                        }
                        if (apiKey != null && !apiKey.isBlank()) {
                            builder.queryParam("key", apiKey);
                        }
                        return builder.build();
                    })
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            ObjectMapper mapper = new ObjectMapper();
            JsonNode items = mapper.readTree(response).path("items");
            if (items.isMissingNode() || !items.isArray()) {
                return Collections.emptyList();
            }

            List<SearchResult> results = new ArrayList<>();
            for (JsonNode item : items) {
                JsonNode info = item.path("volumeInfo");
                String title = info.path("title").asText();
                String author = info.path("authors").path(0).asText("Автор неизвестен");
                String description = info.path("description").asText("");
                String bookId = item.path("id").asText();
                String thumbnail = info.path("imageLinks").path("thumbnail").asText("");

                results.add(new SearchResult(
                        "book",
                        title + " — " + author,
                        "https://books.google.com/books?id=" + bookId,
                        thumbnail,
                        description.length() > 300 ? description.substring(0, 300) + "..." : description,
                        "Google Books"
                ));
            }
            return results;
        } catch (Exception e) {
            log.warn("Google Books API error: {}", e.getMessage());
            return Collections.emptyList();
        }
    }
}
