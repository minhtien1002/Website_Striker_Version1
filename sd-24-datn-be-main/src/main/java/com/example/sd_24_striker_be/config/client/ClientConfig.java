package com.example.sd_24_striker_be.config.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClientConfig {
    
    // Client application runs on port 3000
    @Value("${client.frontend.url:http://localhost:3000}")
    private String clientFrontendUrl;
    
    @Value("${backend.base-url:http://localhost:8085}")
    private String backendUrl;
    
    // Getters
    public String getClientFrontendUrl() {
        return clientFrontendUrl;
    }
    
    public String getBackendUrl() {
        return backendUrl;
    }
}
