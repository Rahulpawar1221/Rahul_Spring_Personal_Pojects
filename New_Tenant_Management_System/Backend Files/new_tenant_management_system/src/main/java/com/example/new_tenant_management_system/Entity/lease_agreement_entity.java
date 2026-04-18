package com.example.new_tenant_management_system.Entity;

import java.time.LocalDateTime;

import com.example.new_tenant_management_system.Entity.tenant_entity;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "lease_agreement")
public class lease_agreement_entity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne
    @JoinColumn(name = "tenant_id", nullable = false)
    private tenant_entity tenant;

    @Column(name = "rent_amount", nullable = false)
    private Double rent_amount;

    @Column(name = "maintenance_amount")
    private Double maintenance_amount;

    @Column(name = "electricity_rate")
    private Double electricity_rate;

    @Column(name = "deposit_amount")
    private Double deposit_amount;

    @Column(name = "start_date")
    private LocalDateTime start_date;

    @Column(name = "end_date")
    private LocalDateTime end_date;

    @Column(name = "created_at")
    private LocalDateTime created_at;
}
