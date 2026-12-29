package com.seointelligence.seo_backend.repository;

import com.seointelligence.seo_backend.entity.CrawledPage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CrawledPageRepository extends JpaRepository<CrawledPage , Long> {

    List<CrawledPage> findByScanId(Long scanId);
}
