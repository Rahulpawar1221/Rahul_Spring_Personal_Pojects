package com.example.new_tenant_management_system.Repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.new_tenant_management_system.Entity.admin_entity;

@Repository
public interface admin_repository extends JpaRepository<admin_entity, Long> {
 
    Optional<admin_entity> findByUsername(String username);
 
    boolean existsByUsername(String username);
 
    boolean existsByEmail(String email);
}
