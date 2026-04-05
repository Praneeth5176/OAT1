package com.example.demo.audit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.List;

@Service
public class AuditLogService {

    private final AuditRecordRepository auditRecordRepository;

    public AuditLogService(AuditRecordRepository auditRecordRepository) {
        this.auditRecordRepository = auditRecordRepository;
    }

    @Transactional
    public synchronized AuditRecordView append(String actor, String action, String resourceType, String resourceId, String details) {
        Instant timestamp = Instant.now();
        String previousHash = auditRecordRepository.findTopByOrderByTimestampDescIdDesc()
                .map(AuditRecordEntity::getEventHash)
                .orElse("GENESIS");
        String payload = timestamp + "|" + actor + "|" + action + "|" + resourceType + "|" + resourceId + "|" + details + "|" + previousHash;
        String eventHash = sha256(payload);
        AuditRecordEntity record = auditRecordRepository.save(new AuditRecordEntity(
                timestamp,
                actor,
                action,
                resourceType,
                resourceId,
                details,
                previousHash,
                eventHash
        ));
        return toView(record);
    }

    public synchronized List<AuditRecordView> readAll() {
        return auditRecordRepository.findAllByOrderByTimestampAscIdAsc().stream()
                .map(this::toView)
                .toList();
    }

    public synchronized List<AuditRecordView> readForResource(String resourceId) {
        List<AuditRecordEntity> records = resourceId == null || resourceId.isBlank()
                ? auditRecordRepository.findAllByOrderByTimestampAscIdAsc()
                : auditRecordRepository.findByResourceIdOrderByTimestampAscIdAsc(resourceId);
        return records.stream().map(this::toView).toList();
    }

    private AuditRecordView toView(AuditRecordEntity record) {
        return new AuditRecordView(
                record.getTimestamp(),
                record.getActor(),
                record.getAction(),
                record.getResourceType(),
                record.getResourceId(),
                record.getDetails(),
                record.getPreviousHash(),
                record.getEventHash()
        );
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder();
            for (byte item : hash) {
                builder.append(String.format("%02x", item));
            }
            return builder.toString();
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to compute audit hash", exception);
        }
    }

    public record AuditRecordView(
            Instant timestamp,
            String actor,
            String action,
            String resourceType,
            String resourceId,
            String details,
            String previousHash,
            String eventHash
    ) implements Serializable {
    }
}
