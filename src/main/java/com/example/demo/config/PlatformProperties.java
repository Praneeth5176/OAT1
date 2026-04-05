package com.example.demo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "platform.spec")
public record PlatformProperties(
        String name,
        String customer,
        String revision,
        int crlScheduleHours,
        int ocspSlaSeconds
) {
}
