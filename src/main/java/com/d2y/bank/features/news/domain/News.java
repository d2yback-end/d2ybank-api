package com.d2y.bank.features.news.domain;

import com.d2y.bank.infrastructure.persistence.base.SoftDeletableEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "news", indexes = {
        @Index(name = "idx_news_type", columnList = "content_type"),
        @Index(name = "idx_news_status", columnList = "status"),
        @Index(name = "idx_news_published", columnList = "published_at"),
        @Index(name = "idx_news_priority", columnList = "priority")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class News extends SoftDeletableEntity {

    @Column(name = "title", nullable = false, length = 300)
    private String title;

    @Column(name = "summary", length = 500)
    private String summary;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "thumbnail_url", length = 500)
    private String thumbnailUrl;

    @Column(name = "banner_url", length = 500)
    private String bannerUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "content_type", nullable = false, length = 20)
    private ContentType contentType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ContentStatus status;

    @Column(name = "priority", nullable = false)
    private int priority = 0;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "deep_link_url", length = 500)
    private String deepLinkUrl;

    @Column(name = "target_audience", length = 100)
    private String targetAudience;

    public boolean isPublished() {
        return status == ContentStatus.PUBLISHED
                && publishedAt != null
                && Instant.now().isAfter(publishedAt)
                && (expiresAt == null || Instant.now().isBefore(expiresAt));
    }
}
