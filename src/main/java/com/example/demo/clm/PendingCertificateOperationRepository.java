package com.example.demo.clm;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PendingCertificateOperationRepository extends JpaRepository<PendingCertificateOperationEntity, String> {
}
