package com.seointelligence.seo_backend.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "http://localhost:5173")
public class TestController {
    private final JdbcTemplate jdbcTemplate;

    public TestController(JdbcTemplate jdbcTemplate){
        this.jdbcTemplate = jdbcTemplate;
    }

@GetMapping("/health")
    public Map<String , Object> health(){
        Integer result  = jdbcTemplate.queryForObject(
                "SELECT 1",
                Integer.class
        );
        return Map.of(
                "application" , "SEO Intelligent",
                "backend" , "Running",
                "database" , result == 1 ? "Connected" : "Failed"
        );
}
}
