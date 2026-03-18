package com.studysync.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Bean
    public WebClient huggingFaceWebClient() {
        return WebClient.builder()
                .baseUrl("https://api-inference.huggingface.co")
                .build();
    }

    @Bean
    public WebClient youtubeWebClient() {
        return WebClient.builder()
                .baseUrl("https://www.googleapis.com")
                .build();
    }

    @Bean public WebClient wikipediaWebClient() {
        return WebClient.builder().baseUrl("https://en.wikipedia.org").build();
    }

    @Bean
    public WebClient edxWebClient() {
        return WebClient.builder()
                .baseUrl("https://www.googleapis.com")
                .build();
    }

    @Bean
    public WebClient devToWebClient() {
        return WebClient.builder()
                .baseUrl("https://dev.to")
                .build();
    }
}

