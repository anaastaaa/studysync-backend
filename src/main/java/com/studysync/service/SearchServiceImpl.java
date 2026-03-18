package com.studysync.service;

import com.studysync.dto.*;
import com.studysync.entity.SearchHistory;
import com.studysync.external.*;
import com.studysync.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SearchServiceImpl implements SearchService {

    private final NlpClient nlpClient;
    private final YoutubeClient youtubeClient;
    private final WikipediaClient wikipediaClient;
    private final EdxClient edxClient;
    private final DevToClient devToClient;
    private final SearchHistoryRepository searchHistoryRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public SearchResponse search(String query, Long userId) {
        List<String> tags = nlpClient.extractTags(query);

        CompletableFuture<List<SearchResult>> ytFuture       = CompletableFuture
                .supplyAsync(() -> youtubeClient.search(tags))
                .exceptionally(ex -> Collections.emptyList());

        CompletableFuture<List<SearchResult>> edxFuture      = CompletableFuture
                .supplyAsync(() -> edxClient.search(tags))
                .exceptionally(ex -> Collections.emptyList());

        CompletableFuture<List<SearchResult>> wikiFuture     = CompletableFuture
                .supplyAsync(() -> wikipediaClient.getSummary(tags))
                .exceptionally(ex -> Collections.emptyList());

        CompletableFuture<List<SearchResult>> devToFuture = CompletableFuture
                .supplyAsync(() -> devToClient.search(tags))
                .exceptionally(ex -> Collections.emptyList());

        CompletableFuture.allOf(ytFuture, edxFuture, wikiFuture, devToFuture).join();

        List<SearchResult> all = new ArrayList<>();
        all.addAll(ytFuture.join());
        all.addAll(devToFuture.join());
        all.addAll(wikiFuture.join());
        all.addAll(edxFuture.join());

        searchHistoryRepository.save(SearchHistory.builder()
                .user(userRepository.getReferenceById(userId))
                .rawQuery(query)
                .extractedTags(String.join(",", tags))
                .build());

        return new SearchResponse(tags, all);
    }

    @Override
    public List<SearchHistoryItem> getHistory(Long userId) {
        return searchHistoryRepository.findTop20ByUserIdOrderBySearchedAtDesc(userId)
                .stream().map(h -> {
                    String raw = h.getExtractedTags();
                    List<String> tagList = (raw == null || raw.isBlank())
                            ? Collections.emptyList()
                            : Arrays.stream(raw.split(","))
                            .map(String::trim)
                            .filter(s -> !s.isEmpty())
                            .collect(Collectors.toList());
                    return new SearchHistoryItem(h.getId(), h.getRawQuery(), tagList,
                            h.getSearchedAt() != null ? h.getSearchedAt().toString() : null);
                }).collect(Collectors.toList());
    }
}