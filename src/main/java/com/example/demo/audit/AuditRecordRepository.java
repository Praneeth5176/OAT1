package com.example.demo.audit;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AuditRecordRepository extends JpaRepository<AuditRecordEntity, Long> {

    List<AuditRecordEntity> findByResourceIdOrderByTimestampAscIdAsc(String resourceId);

    List<AuditRecordEntity> findAllByOrderByTimestampAscIdAsc();

    Optional<AuditRecordEntity> findTopByOrderByTimestampDescIdDesc();
}
