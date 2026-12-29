package com.seointelligence.seo_backend.dto;

public record AuthResponse(
        String message,
        String token,
        String email,
        String name
) {

}
