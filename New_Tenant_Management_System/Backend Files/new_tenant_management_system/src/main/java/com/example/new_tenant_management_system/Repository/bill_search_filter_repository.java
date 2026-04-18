package com.example.new_tenant_management_system.Repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import com.example.new_tenant_management_system.Entity.bill_entity;

@Repository
public interface bill_search_filter_repository
        extends JpaRepository<bill_entity, Long>,
                JpaSpecificationExecutor<bill_entity> {
}