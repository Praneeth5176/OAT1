package com.example.demo.admin;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AdminUserRepository extends JpaRepository<AdminUserEntity, String> {

    Optional<AdminUserEntity> findByEmailIgnoreCase(String email);
}
