package com.example.demo.shared;

import com.example.demo.config.PlatformProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class SpecController {

    private final PlatformProperties properties;

    public SpecController(PlatformProperties properties) {
        this.properties = properties;
    }

    @GetMapping("/ui/spec")
    public Map<String, Object> spec() {
        return Map.of(
                "project", properties.name(),
                "customer", properties.customer(),
                "revision", properties.revision(),
                "crlScheduleHours", properties.crlScheduleHours(),
                "ocspSlaSeconds", properties.ocspSlaSeconds(),
                "implementedModules", List.of("auth", "admin", "ca", "clm", "kms", "reports", "dashboard")
        );
    }

    @GetMapping("/ui/implementation-gaps")
    public List<String> implementationGaps() {
        return List.of(
                "Cloud HSM integration is not implemented; key operations use metadata-only placeholders.",
                "Offline root CA ceremonies are modeled as workflow states only.",
                "OCSP, CRL publishing, CDN distribution, and multi-region replication are represented as status fields, not real services.",
                "MFA, OAuth2, mTLS, SIEM export, WORM audit storage, and restart-safe approval callbacks are still simulated.",
                "PostgreSQL now persists app state, but several platform integrations remain mocked or metadata-only."
        );
    }
}
