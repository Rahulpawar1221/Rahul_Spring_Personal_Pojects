package com.example.new_tenant_management_system.Repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.new_tenant_management_system.Entity.bill_entity;
import com.example.new_tenant_management_system.Entity.tenant_entity;
import com.example.new_tenant_management_system.Enums.BillStatus;

@Repository
public interface bill_repository extends JpaRepository<bill_entity, Long> {

    Optional<bill_entity> findByTenantAndBillingMonth(tenant_entity tenant, String billingMonth);

    List<bill_entity> findByTenantOrderByGeneratedAtDesc(tenant_entity tenant);

    // 🔥 ADD THIS
    List<bill_entity> findByTenant(tenant_entity tenant);
    
    List<bill_entity> findByTenantAndStatusInOrderByGeneratedAtDesc(
            tenant_entity tenant,
            List<BillStatus> statuses
    );
    
    boolean existsByTenantAndStatusIn(tenant_entity tenant,List<BillStatus> statuses);
}