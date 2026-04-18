package com.example.new_tenant_management_system.Dto;

import java.time.LocalDateTime;

import com.example.new_tenant_management_system.Enums.TenantType;

import lombok.Data;

@Data
public class activate_tenant_billing_dto {

    private Long tenant_id;

    private TenantType tenant_type;

    private LocalDateTime start_date; // 🔥 NEW
    
    private Double initial_meter_reading;
}