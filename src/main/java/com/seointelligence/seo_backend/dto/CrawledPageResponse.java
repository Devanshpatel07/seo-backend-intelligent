package com.seointelligence.seo_backend.dto;

import com.seointelligence.seo_backend.entity.CrawledPage;

import java.time.LocalDateTime;

public record CrawledPageResponse(
        String url,
        Integer statusCode,
        String title,
        String metaDescription,
        Integer h1Count,
        Integer internalLinks,
        Integer externalLinks ,
        String canonaicalUrl ,
        Integer wordCount,
        LocalDateTime fetchedAt
){

    public static CrawledPageResponse from(CrawledPage page){
        return new CrawledPageResponse(
                page.getUrl(),
                page.getStatusCode(),
                page.getTitle(),
                page.getMetaDescription(),
                page.getH1Count(),
                page.getInternalLinks(),
                page.getExternalLinks(),
                page.getCanonicalUrl(),
                page.getWordCount(),
                page.getFetchedAt()
        );
    }
}
