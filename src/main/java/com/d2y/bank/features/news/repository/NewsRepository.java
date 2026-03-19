package com.d2y.bank.features.news.repository;

import com.d2y.bank.features.news.domain.ContentStatus;
import com.d2y.bank.features.news.domain.ContentType;
import com.d2y.bank.features.news.domain.News;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.UUID;

@Repository
public interface NewsRepository extends JpaRepository<News, UUID> {

    Page<News> findByContentTypeAndStatusAndDeletedFalseOrderByPriorityDescPublishedAtDesc(
            ContentType contentType, ContentStatus status, Pageable pageable);

    @Query("""
            SELECT n FROM News n
            WHERE n.status = 'PUBLISHED'
            AND n.deleted = false
            AND n.publishedAt <= :now
            AND (n.expiresAt IS NULL OR n.expiresAt > :now)
            ORDER BY n.priority DESC, n.publishedAt DESC
            """)
    Page<News> findActivePublished(@Param("now") Instant now, Pageable pageable);

    @Query("""
            SELECT n FROM News n
            WHERE n.contentType = :type
            AND n.status = 'PUBLISHED'
            AND n.deleted = false
            AND n.publishedAt <= :now
            AND (n.expiresAt IS NULL OR n.expiresAt > :now)
            ORDER BY n.priority DESC, n.publishedAt DESC
            """)
    Page<News> findActivePublishedByType(
            @Param("type") ContentType type,
            @Param("now") Instant now,
            Pageable pageable);

    Page<News> findByDeletedFalseOrderByCreatedAtDesc(Pageable pageable);
}
