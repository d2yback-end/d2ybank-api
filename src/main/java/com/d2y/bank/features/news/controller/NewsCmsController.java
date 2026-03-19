package com.d2y.bank.features.news.controller;

import com.d2y.bank.common.constants.AppConstants;
import com.d2y.bank.common.response.ApiResponse;
import com.d2y.bank.common.response.PageResponse;
import com.d2y.bank.features.news.dto.NewsDto;
import com.d2y.bank.features.news.service.NewsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

/**
 * CMS News Controller — Internal Bank Staff API.
 *
 * All endpoints require ADMIN or OPERATOR role.
 */
@RestController
@RequestMapping(AppConstants.API_V1_CMS + "/news")
@RequiredArgsConstructor
public class NewsCmsController {

    private final NewsService newsService;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ResponseEntity<ApiResponse<PageResponse<NewsDto.NewsResponse>>> getAllNews(
            @RequestParam(defaultValue = AppConstants.DEFAULT_PAGE) int page,
            @RequestParam(defaultValue = AppConstants.DEFAULT_PAGE_SIZE) int size) {

        PageResponse<NewsDto.NewsResponse> response = newsService.getAllNewsForCms(page, size);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ResponseEntity<ApiResponse<NewsDto.NewsResponse>> createNews(
            @Valid @RequestBody NewsDto.CreateRequest request) {

        NewsDto.NewsResponse response = newsService.createNews(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @PutMapping("/{newsId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ResponseEntity<ApiResponse<NewsDto.NewsResponse>> updateNews(
            @PathVariable String newsId,
            @Valid @RequestBody NewsDto.UpdateRequest request) {

        NewsDto.NewsResponse response = newsService.updateNews(newsId, request);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PostMapping("/{newsId}/publish")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> publishNews(@PathVariable String newsId) {
        newsService.publishNews(newsId);
        return ResponseEntity.ok(ApiResponse.ok());
    }

    @PostMapping("/{newsId}/archive")
    @PreAuthorize("hasAnyRole('ADMIN', 'OPERATOR')")
    public ResponseEntity<ApiResponse<Void>> archiveNews(@PathVariable String newsId) {
        newsService.archiveNews(newsId);
        return ResponseEntity.ok(ApiResponse.ok());
    }

    @DeleteMapping("/{newsId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteNews(@PathVariable String newsId,
                                                         Authentication authentication) {
        newsService.deleteNews(newsId, authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok());
    }
}
