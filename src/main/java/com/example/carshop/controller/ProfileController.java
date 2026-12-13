package com.example.carshop.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static com.example.carshop.config.OpenApiConfig.BASIC_AUTH;

@RestController
public class ProfileController {
    @GetMapping(value = "/api/profile", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Get the authenticated user's profile")
    @SecurityRequirement(name = BASIC_AUTH)
    public ProfileResponse profile(Authentication authentication) {
        return new ProfileResponse(authentication.getName(), authentication.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority).toList());
    }

    public record ProfileResponse(String username, List<String> authorities) {
    }
}
