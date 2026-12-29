package com.seointelligence.seo_backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(

        @NotBlank(message = "Name is required")
        @Size(min = 2 , max = 100 , message = "name must contain 2 to 100 characters")
        String name,

        @NotBlank(message = "Email is requird")
        @Email(message = "Email a valid email address")
        String email,

        @NotBlank(message = "Password is reuired")
        @Size(min = 8 , max = 72 , message = "Password must contain 8 to 72 characters")
        String password
) {

}
