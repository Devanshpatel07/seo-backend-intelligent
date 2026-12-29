package com.seointelligence.seo_backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.aspectj.bridge.IMessage;

public record ScanRequest(

        @NotBlank(message = "Website URL is requird")
        @Size(max = 2048 , message = "URL is too long")
        String url,

        @Min(1)
        @Max(20)
        Integer maxPages
){
}
