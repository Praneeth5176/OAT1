package com.example.demo.kms.security;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@EnableConfigurationProperties(KmsSecurityProperties.class)
public class KmsApiSecurityConfig implements WebMvcConfigurer {

    private final KmsApiSecurityInterceptor kmsApiSecurityInterceptor;

    public KmsApiSecurityConfig(KmsApiSecurityInterceptor kmsApiSecurityInterceptor) {
        this.kmsApiSecurityInterceptor = kmsApiSecurityInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(kmsApiSecurityInterceptor)
                .addPathPatterns("/kms/v1/**");
    }
}
