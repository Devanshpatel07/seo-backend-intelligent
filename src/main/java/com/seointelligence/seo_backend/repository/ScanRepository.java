package com.seointelligence.seo_backend.repository;
import com.seointelligence.seo_backend.entity.WebsiteScan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ScanRepository
        extends JpaRepository<WebsiteScan, Long> {

    List<WebsiteScan> findByUserIdOrderByStartedAtDesc(Long userId);

    Optional<WebsiteScan> findByIdAndUserId(Long id, Long userId);
}
