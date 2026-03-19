package com.d2y.bank.features.news.service;

import com.d2y.bank.common.exceptions.ResourceNotFoundException;
import com.d2y.bank.common.response.PageResponse;
import com.d2y.bank.features.news.domain.ContentStatus;
import com.d2y.bank.features.news.domain.ContentType;
import com.d2y.bank.features.news.domain.News;
import com.d2y.bank.features.news.dto.NewsDto;
import com.d2y.bank.features.news.repository.NewsRepository;
import com.d2y.bank.monitoring.audit.AuditAction;
import com.d2y.bank.monitoring.audit.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * News/Promo Service.
 *
 * Client-facing read operations are cached in Redis (cache name: "news_content").
 * CMS write operations evict the cache to ensure freshness.
 *
 * Content lifecycle:
 *   DRAFT → PUBLISHED → ARCHIVED / EXPIRED
 *   Only PUBLISHED content with valid date ranges is shown to customers.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NewsService {

    private final NewsRepository newsRepository;
    private final AuditService auditService;

    // ═══════════════════════════════════════════════════════════
    // CLIENT API (Read, Cached)
    // ═══════════════════════════════════════════════════════════

    /**
     * Returns published, non-expired news for the client app.
     * Cached in Redis for 5 minutes (configured in RedisCacheConfig).
     */
    @Cacheable(value = "news_content", key = "'published:all:' + #page + ':' + #size")
    @Transactional(readOnly = true)
    public PageResponse<NewsDto.NewsListItem> getPublishedNews(int page, int size) {
        Page<News> newsPage = newsRepository.findActivePublished(
                Instant.now(), PageRequest.of(page, size));

        List<NewsDto.NewsListItem> items = newsPage.getContent().stream()
                .map(this::toListItem)
                .toList();

        return PageResponse.from(items, newsPage);
    }

    @Cacheable(value = "news_content", key = "'published:' + #type.name() + ':' + #page + ':' + #size")
    @Transactional(readOnly = true)
    public PageResponse<NewsDto.NewsListItem> getPublishedNewsByType(ContentType type, int page, int size) {
        Page<News> newsPage = newsRepository.findActivePublishedByType(
                type, Instant.now(), PageRequest.of(page, size));

        List<NewsDto.NewsListItem> items = newsPage.getContent().stream()
                .map(this::toListItem)
                .toList();

        return PageResponse.from(items, newsPage);
    }

    @Transactional(readOnly = true)
    public NewsDto.NewsResponse getNewsDetail(String newsId) {
        News news = newsRepository.findById(UUID.fromString(newsId))
                .filter(n -> !n.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("News", "id", newsId));

        return toResponse(news);
    }

    // ═══════════════════════════════════════════════════════════
    // CMS API (Write, Cache-Evicting)
    // ═══════════════════════════════════════════════════════════

    @CacheEvict(value = {"news_content", "promo_content"}, allEntries = true)
    @Transactional
    public NewsDto.NewsResponse createNews(NewsDto.CreateRequest request) {
        News news = News.builder()
                .title(request.getTitle())
                .summary(request.getSummary())
                .content(request.getContent())
                .thumbnailUrl(request.getThumbnailUrl())
                .bannerUrl(request.getBannerUrl())
                .contentType(request.getContentType())
                .status(ContentStatus.DRAFT)
                .priority(request.getPriority())
                .publishedAt(request.getPublishedAt())
                .expiresAt(request.getExpiresAt())
                .deepLinkUrl(request.getDeepLinkUrl())
                .targetAudience(request.getTargetAudience())
                .build();

        News saved = newsRepository.save(news);

        auditService.log(AuditAction.NEWS_CREATE, "News", saved.getId().toString(),
                "News created: " + saved.getTitle());

        log.info("News created: id={} title={}", saved.getId(), saved.getTitle());
        return toResponse(saved);
    }

    @CacheEvict(value = {"news_content", "promo_content"}, allEntries = true)
    @Transactional
    public NewsDto.NewsResponse updateNews(String newsId, NewsDto.UpdateRequest request) {
        News news = newsRepository.findById(UUID.fromString(newsId))
                .filter(n -> !n.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("News", "id", newsId));

        String oldTitle = news.getTitle();

        if (request.getTitle() != null) news.setTitle(request.getTitle());
        if (request.getSummary() != null) news.setSummary(request.getSummary());
        if (request.getContent() != null) news.setContent(request.getContent());
        if (request.getThumbnailUrl() != null) news.setThumbnailUrl(request.getThumbnailUrl());
        if (request.getBannerUrl() != null) news.setBannerUrl(request.getBannerUrl());
        if (request.getPriority() != null) news.setPriority(request.getPriority());
        if (request.getPublishedAt() != null) news.setPublishedAt(request.getPublishedAt());
        if (request.getExpiresAt() != null) news.setExpiresAt(request.getExpiresAt());
        if (request.getDeepLinkUrl() != null) news.setDeepLinkUrl(request.getDeepLinkUrl());
        if (request.getTargetAudience() != null) news.setTargetAudience(request.getTargetAudience());

        News saved = newsRepository.save(news);

        auditService.log(AuditAction.NEWS_UPDATE, "News", newsId,
                "News updated: " + oldTitle, oldTitle, saved.getTitle());

        return toResponse(saved);
    }

    @CacheEvict(value = {"news_content", "promo_content"}, allEntries = true)
    @Transactional
    public void publishNews(String newsId) {
        News news = newsRepository.findById(UUID.fromString(newsId))
                .filter(n -> !n.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("News", "id", newsId));

        news.setStatus(ContentStatus.PUBLISHED);
        if (news.getPublishedAt() == null) {
            news.setPublishedAt(Instant.now());
        }
        newsRepository.save(news);

        auditService.log(AuditAction.NEWS_UPDATE, "News", newsId,
                "News published: " + news.getTitle());
    }

    @CacheEvict(value = {"news_content", "promo_content"}, allEntries = true)
    @Transactional
    public void archiveNews(String newsId) {
        News news = newsRepository.findById(UUID.fromString(newsId))
                .filter(n -> !n.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("News", "id", newsId));

        news.setStatus(ContentStatus.ARCHIVED);
        newsRepository.save(news);

        auditService.log(AuditAction.NEWS_UPDATE, "News", newsId,
                "News archived: " + news.getTitle());
    }

    @CacheEvict(value = {"news_content", "promo_content"}, allEntries = true)
    @Transactional
    public void deleteNews(String newsId, String deletedBy) {
        News news = newsRepository.findById(UUID.fromString(newsId))
                .filter(n -> !n.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("News", "id", newsId));

        news.softDelete(deletedBy);
        newsRepository.save(news);

        auditService.log(AuditAction.NEWS_DELETE, "News", newsId,
                "News soft-deleted: " + news.getTitle());
    }

    /**
     * CMS listing — shows all news including drafts and archived.
     */
    @Transactional(readOnly = true)
    public PageResponse<NewsDto.NewsResponse> getAllNewsForCms(int page, int size) {
        Page<News> newsPage = newsRepository.findByDeletedFalseOrderByCreatedAtDesc(
                PageRequest.of(page, size));

        List<NewsDto.NewsResponse> items = newsPage.getContent().stream()
                .map(this::toResponse)
                .toList();

        return PageResponse.from(items, newsPage);
    }

    // ═══════════════════════════════════════════════════════════
    // MAPPERS
    // ═══════════════════════════════════════════════════════════

    private NewsDto.NewsResponse toResponse(News news) {
        return NewsDto.NewsResponse.builder()
                .id(news.getId().toString())
                .title(news.getTitle())
                .summary(news.getSummary())
                .content(news.getContent())
                .thumbnailUrl(news.getThumbnailUrl())
                .bannerUrl(news.getBannerUrl())
                .contentType(news.getContentType().name())
                .status(news.getStatus().name())
                .priority(news.getPriority())
                .publishedAt(news.getPublishedAt())
                .expiresAt(news.getExpiresAt())
                .deepLinkUrl(news.getDeepLinkUrl())
                .createdAt(news.getCreatedAt())
                .build();
    }

    private NewsDto.NewsListItem toListItem(News news) {
        return NewsDto.NewsListItem.builder()
                .id(news.getId().toString())
                .title(news.getTitle())
                .summary(news.getSummary())
                .thumbnailUrl(news.getThumbnailUrl())
                .contentType(news.getContentType().name())
                .publishedAt(news.getPublishedAt())
                .build();
    }
}
