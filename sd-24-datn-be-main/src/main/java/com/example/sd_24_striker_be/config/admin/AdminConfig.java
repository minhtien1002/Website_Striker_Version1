package com.example.sd_24_striker_be.config.admin;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AdminConfig {
    
    // Admin application runs on port 5173
    @Value("${admin.frontend.url:http://localhost:5173}")
    private String adminFrontendUrl;
    
    @Value("${backend.base-url:http://localhost:8085}")
    private String backendUrl;
    
    // Getters
    public String getAdminFrontendUrl() {
        return adminFrontendUrl;
    }
    
    public String getBackendUrl() {
        return backendUrl;
    }
}
