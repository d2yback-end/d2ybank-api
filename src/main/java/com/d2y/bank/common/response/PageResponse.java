package com.d2y.bank.common.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Page;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PageResponse<T> {

    private List<T> content;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;
    private boolean first;
    private boolean last;

    public static <T> PageResponse<T> from(Page<T> pageData) {
        return PageResponse.<T>builder()
                .content(pageData.getContent())
                .page(pageData.getNumber())
                .size(pageData.getSize())
                .totalElements(pageData.getTotalElements())
                .totalPages(pageData.getTotalPages())
                .first(pageData.isFirst())
                .last(pageData.isLast())
                .build();
    }

    /**
     * For cases where entity→DTO mapping happens externally:
     * pass the mapped list + original Page metadata.
     */
    public static <T> PageResponse<T> from(List<T> content, Page<?> pageMetadata) {
        return PageResponse.<T>builder()
                .content(content)
                .page(pageMetadata.getNumber())
                .size(pageMetadata.getSize())
                .totalElements(pageMetadata.getTotalElements())
                .totalPages(pageMetadata.getTotalPages())
                .first(pageMetadata.isFirst())
                .last(pageMetadata.isLast())
                .build();
    }
}
