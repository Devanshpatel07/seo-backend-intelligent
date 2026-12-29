package com.seointelligence.seo_backend.dto;

import com.seointelligence.seo_backend.entity.CrawledPage;
import com.seointelligence.seo_backend.entity.WebsiteScan;

import java.time.LocalDateTime;
import java.util.List;

public record  ScanResponse (
    Long id,
    String rootUrl,
    String status,
    Integer totalPages,
    LocalDateTime startedAt,
    LocalDateTime completedAt,
    String errorMessage,
    List<CrawledPageResponse> pages
) {
    public static ScanResponse from(WebsiteScan scan){
        List<CrawledPageResponse> pageResponses =
                scan.getPages().stream()
                        .map(CrawledPageResponse :: from)
                        .toList();

        return new ScanResponse(
                scan.getId(),
                scan.getRootUrl(),
                scan.getStatus(),
                scan.getTotalPages(),
                scan.getStartedAt(),
                scan.getCompletedAt(),
                scan.getErrorMessage(),
                pageResponses
        );
    }
}
