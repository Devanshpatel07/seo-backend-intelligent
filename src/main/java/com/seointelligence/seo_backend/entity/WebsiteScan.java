package com.seointelligence.seo_backend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "website_scans")
public class WebsiteScan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 2048)
    private String rootUrl;

    @Column(nullable = false)
    private String status;

    private Integer totalPages = 0;

    private LocalDateTime startedAt;

    private LocalDateTime completedAt;

    @Column(length = 1000)
    private String errorMessage;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @OneToMany(
            mappedBy = "scan",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<CrawledPage> pages = new ArrayList<>();

    public WebsiteScan() {
    }

    public WebsiteScan(String rootUrl, User user) {
        this.rootUrl = rootUrl;
        this.user = user;
        this.status = "RUNNING";
        this.startedAt = LocalDateTime.now();
        this.totalPages = 0;
    }

    public void addPage(CrawledPage page) {
        pages.add(page);
        page.setScan(this);
    }

    public Long getId() {
        return id;
    }

    public String getRootUrl() {
        return rootUrl;
    }

    public String getStatus() {
        return status;
    }

    public Integer getTotalPages() {
        return totalPages;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public LocalDateTime getCompletedAt() {
        return completedAt;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public User getUser() {
        return user;
    }

    public List<CrawledPage> getPages() {
        return pages;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setTotalPages(Integer totalPages) {
        this.totalPages = totalPages;
    }

    public void setCompletedAt(LocalDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }
}