package com.d2y.bank.features.news.controller;

import com.d2y.bank.common.constants.AppConstants;
import com.d2y.bank.common.response.ApiResponse;
import com.d2y.bank.common.response.PageResponse;
import com.d2y.bank.features.news.domain.ContentType;
import com.d2y.bank.features.news.dto.NewsDto;
import com.d2y.bank.features.news.service.NewsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Public News/Promo Controller — Client App API.
 *
 * These endpoints are public (no auth required) because
 * news and promo content is shown on the app's home screen
 * before and after login.
 */
@RestController
@RequestMapping(AppConstants.API_V1_PUB + "/news")
@RequiredArgsConstructor
public class NewsClientController {

    private final NewsService newsService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<NewsDto.NewsListItem>>> getPublishedNews(
            @RequestParam(defaultValue = AppConstants.DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = AppConstants.DEFAULT_PAGE_SIZE) int size) {

        PageResponse<NewsDto.NewsListItem> response = newsService.getPublishedNews(page, size);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @GetMapping("/type/{contentType}")
    public ResponseEntity<ApiResponse<PageResponse<NewsDto.NewsListItem>>> getByType(
            @PathVariable ContentType contentType,
            @RequestParam(defaultValue = AppConstants.DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = AppConstants.DEFAULT_PAGE_SIZE) int size) {

        PageResponse<NewsDto.NewsListItem> response = newsService.getPublishedNewsByType(contentType, page, size);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @GetMapping("/{newsId}")
    public ResponseEntity<ApiResponse<NewsDto.NewsResponse>> getNewsDetail(@PathVariable String newsId) {
        NewsDto.NewsResponse response = newsService.getNewsDetail(newsId);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }
}
