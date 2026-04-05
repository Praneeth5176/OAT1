package com.example.demo.kms.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.server.ResponseStatusException;

@Component
public class KmsApiSecurityInterceptor implements HandlerInterceptor {

    private final KmsSecurityProperties properties;

    public KmsApiSecurityInterceptor(KmsSecurityProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (properties.requireMtls()) {
            String clientCertificate = request.getHeader(properties.clientCertHeader());
            if (clientCertificate == null || clientCertificate.isBlank()) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "mTLS client certificate header is required for KMS APIs");
            }
        }

        if (properties.requireOAuth2()) {
            String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
            String scope = request.getHeader("X-OAuth-Scopes");
            boolean bearerTokenPresent = authorization != null && authorization.startsWith("Bearer ");
            boolean scopePresent = scope != null && scope.contains(properties.requiredScope());
            if (!bearerTokenPresent || !scopePresent) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "OAuth2 bearer token with required KMS scope is required");
            }
        }

        return true;
    }
}
