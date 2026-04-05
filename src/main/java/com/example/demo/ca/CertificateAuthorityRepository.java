package com.example.demo.ca;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CertificateAuthorityRepository extends JpaRepository<CertificateAuthorityEntity, String> {
}
