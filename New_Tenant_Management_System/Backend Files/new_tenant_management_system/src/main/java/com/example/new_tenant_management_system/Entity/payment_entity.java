package com.example.new_tenant_management_system.Entity;

import java.time.LocalDateTime;

import com.example.new_tenant_management_system.Enums.PaymentMethod;
import com.example.new_tenant_management_system.Enums.PaymentStatus;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "payment")
public class payment_entity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ✅ FIXED RELATIONSHIP
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bill_id", nullable = false)
    private bill_entity bill;

    @Column(name = "amount")
    private Double amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method")
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status")
    private PaymentStatus paymentStatus;

    @Column(name = "reference")
    private String reference;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;
}