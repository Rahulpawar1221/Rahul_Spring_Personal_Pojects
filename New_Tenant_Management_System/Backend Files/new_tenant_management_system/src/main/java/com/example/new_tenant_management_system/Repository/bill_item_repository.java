package com.example.new_tenant_management_system.Repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.new_tenant_management_system.Entity.bill_item_entity;
import com.example.new_tenant_management_system.Entity.bill_entity;

@Repository
public interface bill_item_repository extends JpaRepository<bill_item_entity, Long> {

    List<bill_item_entity> findByBill(bill_entity bill);
    
    void deleteByBillId(Long billId);
}