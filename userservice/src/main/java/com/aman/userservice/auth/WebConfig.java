package com.aman.userservice.auth;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Paths are relative to the /users context path; auth endpoints are public
        registry.addInterceptor(new RequestIntercepter())
                .excludePathPatterns("/auth/**");
    }
}
