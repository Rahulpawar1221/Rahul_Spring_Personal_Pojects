package com.example.new_tenant_management_system.Entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "electricity_reading")
public class electricity_reading_entity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tenant_id", nullable = false)
    private Long tenantId;

    @Column(name = "previous_reading", nullable = false)
    private Double previous_reading;

    @Column(name = "current_reading", nullable = false)
    private Double current_reading;

    @Column(name = "units_consumed")
    private Double units_consumed;

    @Column(name = "reading_date")
    private LocalDateTime readingDate;
}
