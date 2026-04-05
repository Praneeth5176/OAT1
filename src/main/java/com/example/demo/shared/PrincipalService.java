package com.example.demo.shared;

import com.example.demo.admin.AdminUserEntity;
import com.example.demo.admin.AdminUserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;

@Service
public class PrincipalService {

    private final PrincipalRepository principalRepository;
    private final AdminUserRepository adminUserRepository;

    public PrincipalService(PrincipalRepository principalRepository, AdminUserRepository adminUserRepository) {
        this.principalRepository = principalRepository;
        this.adminUserRepository = adminUserRepository;
    }

    @Transactional
    public PrincipalEntity resolveOrCreate(String identifier) {
        return resolveOrCreate(identifier, identifier, "EXTERNAL");
    }

    @Transactional
    public PrincipalEntity resolveOrCreate(String identifier, String displayName, String principalType) {
        if (identifier == null || identifier.isBlank()) {
            throw new IllegalArgumentException("Principal identifier is required");
        }

        AdminUserEntity adminUser = adminUserRepository.findById(identifier)
                .or(() -> adminUserRepository.findByEmailIgnoreCase(identifier))
                .orElse(null);
        if (adminUser != null) {
            return upsertAdminUserPrincipal(adminUser);
        }

        return principalRepository.findByExternalRefIgnoreCase(identifier)
                .orElseGet(() -> principalRepository.save(new PrincipalEntity(
                        generatedPrincipalId(identifier),
                        identifier,
                        displayName == null || displayName.isBlank() ? identifier : displayName,
                        principalType,
                        Instant.now()
                )));
    }

    @Transactional
    public PrincipalEntity upsertAdminUserPrincipal(AdminUserEntity adminUser) {
        PrincipalEntity principal = principalRepository.findById(adminUser.getId())
                .orElse(new PrincipalEntity(adminUser.getId(), adminUser.getEmail(), adminUser.getDisplayName(), "ADMIN_USER", adminUser.getCreatedAt()));
        principal.setExternalRef(adminUser.getEmail());
        principal.setDisplayName(adminUser.getDisplayName());
        principal.setPrincipalType("ADMIN_USER");
        return principalRepository.save(principal);
    }

    private String generatedPrincipalId(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.toLowerCase().getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder("pr_");
            for (int index = 0; index < 12; index++) {
                builder.append(String.format("%02x", bytes[index]));
            }
            return builder.toString();
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to create principal id", exception);
        }
    }
}
