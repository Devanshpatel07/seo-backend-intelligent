package com.seointelligence.seo_backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "crawled_pages",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_scan_page_url",
                        columnNames = {"scan_id", "url"}
                )
        }
)
public class CrawledPage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 2048)
    private String url;

    private Integer statusCode;

    @Column(length = 500)
    private String title;

    @Column(length = 1000)
    private String metaDescription;

    private Integer h1Count;

    private Integer internalLinks;

    private Integer externalLinks;

    @Column(length = 2048)
    private String canonicalUrl;

    private Integer wordCount;

    private LocalDateTime fetchedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "scan_id", nullable = false)
    private WebsiteScan scan;

    public CrawledPage() {
    }

    public String getUrl() {
        return url;
    }

    public Integer getStatusCode() {
        return statusCode;
    }

    public String getTitle() {
        return title;
    }

    public String getMetaDescription() {
        return metaDescription;
    }

    public Integer getH1Count() {
        return h1Count;
    }

    public Integer getInternalLinks() {
        return internalLinks;
    }

    public Integer getExternalLinks() {
        return externalLinks;
    }

    public String getCanonicalUrl() {
        return canonicalUrl;
    }

    public Integer getWordCount() {
        return wordCount;
    }

    public LocalDateTime getFetchedAt() {
        return fetchedAt;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public void setStatusCode(Integer statusCode) {
        this.statusCode = statusCode;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setMetaDescription(String metaDescription) {
        this.metaDescription = metaDescription;
    }

    public void setH1Count(Integer h1Count) {
        this.h1Count = h1Count;
    }

    public void setInternalLinks(Integer internalLinks) {
        this.internalLinks = internalLinks;
    }

    public void setExternalLinks(Integer externalLinks) {
        this.externalLinks = externalLinks;
    }

    public void setCanonicalUrl(String canonicalUrl) {
        this.canonicalUrl = canonicalUrl;
    }

    public void setWordCount(Integer wordCount) {
        this.wordCount = wordCount;
    }

    public void setFetchedAt(LocalDateTime fetchedAt) {
        this.fetchedAt = fetchedAt;
    }

    public void setScan(WebsiteScan scan) {
        this.scan = scan;
    }
}
