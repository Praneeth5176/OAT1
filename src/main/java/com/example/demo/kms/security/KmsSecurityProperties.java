package com.example.demo.kms.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "platform.kms.api")
public record KmsSecurityProperties(
        boolean requireMtls,
        boolean requireOAuth2,
        String clientCertHeader,
        String requiredScope
) {
}
