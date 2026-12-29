package com.seointelligence.seo_backend.controller;

import com.seointelligence.seo_backend.dto.ScanRequest;
import com.seointelligence.seo_backend.dto.ScanResponse;
import com.seointelligence.seo_backend.entity.User;
import com.seointelligence.seo_backend.entity.WebsiteScan;
import com.seointelligence.seo_backend.repository.ScanRepository;
import com.seointelligence.seo_backend.service.WebsiteCrawlerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.http.HttpClient;
import java.util.List;

@RestController
@RequestMapping("/api/scans")
public class ScanController {
    private final WebsiteCrawlerService crawlerService;
    private  final ScanRepository scanRepository;

    public ScanController(
            WebsiteCrawlerService crawlerService,
            ScanRepository scanRepository
    ){
        this.crawlerService = crawlerService;
        this.scanRepository = scanRepository;
    }

    @PostMapping
    public ResponseEntity<ScanResponse> startScan(
            @Valid @RequestBody ScanRequest request ,
            @AuthenticationPrincipal User user

            ) {
        WebsiteScan scan = crawlerService.startScan(
                request.url(),
                request.maxPages(),
                user
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ScanResponse.from(scan));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ScanResponse> getScan(
            @PathVariable Long id,
            @AuthenticationPrincipal User user
    ){
        WebsiteScan scan = scanRepository
                .findByIdAndUserId(id , user.getId())
                .orElseThrow(() ->
        new IllegalArgumentException("Scan not found")
                );
        return ResponseEntity.ok(
                crawlerService.getScanResponse(scan)
        );

    }
@GetMapping
    public ResponseEntity<List<ScanResponse>> getMyScans(
            @AuthenticationPrincipal User user
){
        List<ScanResponse> scans = crawlerService.getMyScans(user.getId());

        return  ResponseEntity.ok(scans);
        }
}
