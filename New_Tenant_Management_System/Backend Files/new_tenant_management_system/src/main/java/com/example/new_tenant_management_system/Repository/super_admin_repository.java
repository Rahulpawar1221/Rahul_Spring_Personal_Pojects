package com.example.new_tenant_management_system.Repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.new_tenant_management_system.Entity.super_admin_entity;

@Repository
public interface super_admin_repository extends JpaRepository<super_admin_entity, Long> {
 
    Optional<super_admin_entity> findByUsername(String username);
}