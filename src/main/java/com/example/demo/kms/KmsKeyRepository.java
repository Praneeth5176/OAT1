package com.example.demo.kms;

import org.springframework.data.jpa.repository.JpaRepository;

public interface KmsKeyRepository extends JpaRepository<KmsKeyEntity, String> {
}
