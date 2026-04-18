package com.example.new_tenant_management_system.Dto;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class landlord_tenant_update_dto {
    private String current_address;
    private LocalDateTime lease_start_date;
    private LocalDateTime lease_end_date;
    private Double monthly_rent;
}
