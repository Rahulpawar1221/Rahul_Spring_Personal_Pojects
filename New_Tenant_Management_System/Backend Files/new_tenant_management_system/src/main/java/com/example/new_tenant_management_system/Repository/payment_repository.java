package com.example.new_tenant_management_system.Repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.new_tenant_management_system.Entity.payment_entity;
import com.example.new_tenant_management_system.Enums.PaymentStatus;
import com.example.new_tenant_management_system.Entity.bill_entity;

@Repository
public interface payment_repository extends JpaRepository<payment_entity, Long> {

    // ✅ FIXED
    List<payment_entity> findByBill(bill_entity bill);

    // OPTIONAL (if needed)
    List<payment_entity> findByBillIn(List<bill_entity> bills);
    
    void deleteByBillId(Long billId);

    List<payment_entity> findByBillAndPaymentStatus(bill_entity bill, PaymentStatus status);

    boolean existsByBillAndPaymentStatus(bill_entity bill, PaymentStatus status);
    
    @Query("SELECT p FROM payment_entity p WHERE p.bill.id IN :billIds")
    List<payment_entity> findByBillIdIn(@Param("billIds") List<Long> billIds);
}