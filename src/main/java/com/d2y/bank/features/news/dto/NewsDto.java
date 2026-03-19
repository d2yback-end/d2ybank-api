package com.d2y.bank.features.news.dto;

import com.d2y.bank.features.news.domain.ContentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

public final class NewsDto {

    private NewsDto() {}

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreateRequest {

        @NotBlank(message = "Title is required")
        private String title;

        private String summary;

        @NotBlank(message = "Content is required")
        private String content;

        private String thumbnailUrl;
        private String bannerUrl;

        @NotNull(message = "Content type is required")
        private ContentType contentType;

        private int priority;
        private Instant publishedAt;
        private Instant expiresAt;
        private String deepLinkUrl;
        private String targetAudience;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpdateRequest {

        private String title;
        private String summary;
        private String content;
        private String thumbnailUrl;
        private String bannerUrl;
        private Integer priority;
        private Instant publishedAt;
        private Instant expiresAt;
        private String deepLinkUrl;
        private String targetAudience;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NewsResponse {
        private String id;
        private String title;
        private String summary;
        private String content;
        private String thumbnailUrl;
        private String bannerUrl;
        private String contentType;
        private String status;
        private int priority;
        private Instant publishedAt;
        private Instant expiresAt;
        private String deepLinkUrl;
        private Instant createdAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NewsListItem {
        private String id;
        private String title;
        private String summary;
        private String thumbnailUrl;
        private String contentType;
        private Instant publishedAt;
    }
}
