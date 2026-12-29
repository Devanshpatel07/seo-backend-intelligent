package com.seointelligence.seo_backend.controller;

import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/test")
public class ProtectedController {

    @GetMapping("/protected")
    public Map<String, String> protectedApi() {

        return Map.of(
                "message",
                "Authentication successful! You accessed a protected API."
        );
    }
}