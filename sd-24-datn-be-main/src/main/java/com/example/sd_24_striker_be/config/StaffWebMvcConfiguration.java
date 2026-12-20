package com.example.sd_24_striker_be.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class StaffWebMvcConfiguration implements WebMvcConfigurer {
    private final StaffAuthorizationInterceptor staffAuthorizationInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(staffAuthorizationInterceptor).addPathPatterns("/api/**");
    }
}
