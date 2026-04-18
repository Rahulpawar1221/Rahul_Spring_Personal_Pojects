package com.example.new_tenant_management_system.Repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.new_tenant_management_system.Entity.lease_agreement_entity;
import com.example.new_tenant_management_system.Entity.tenant_entity;

@Repository
public interface lease_agreement_repository extends JpaRepository<lease_agreement_entity, Long> {

    Optional<lease_agreement_entity> findByTenant(tenant_entity tenant);
    
    void deleteByTenant(tenant_entity tenant);
}