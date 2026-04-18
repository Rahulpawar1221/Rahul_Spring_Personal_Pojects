package com.example.new_tenant_management_system.Entity;

import java.time.LocalDateTime;
import java.util.List;

import com.example.new_tenant_management_system.Entity.tenant_entity;
import com.example.new_tenant_management_system.Enums.BillStatus;

import java.time.LocalDateTime;
import java.util.List;

import com.example.new_tenant_management_system.Enums.BillStatus;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "bill")
public class bill_entity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private tenant_entity tenant;

    // 🔥 FIXED
    @Column(name = "billing_month", nullable = false)
    private String billingMonth;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private BillStatus status;

    // 🔥 FIXED
    @Column(name = "total_amount")
    private Double totalAmount;

    // 🔥 FIXED
    @Column(name = "due_date")
    private LocalDateTime dueDate;

    // 🔥 FIXED
    @Column(name = "generated_at")
    private LocalDateTime generatedAt;

    @OneToMany(mappedBy = "bill", cascade = CascadeType.ALL)
    private List<bill_item_entity> items;
}
