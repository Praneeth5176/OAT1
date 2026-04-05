package com.example.demo.shared;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PrincipalRepository extends JpaRepository<PrincipalEntity, String> {

    Optional<PrincipalEntity> findByExternalRefIgnoreCase(String externalRef);
}
