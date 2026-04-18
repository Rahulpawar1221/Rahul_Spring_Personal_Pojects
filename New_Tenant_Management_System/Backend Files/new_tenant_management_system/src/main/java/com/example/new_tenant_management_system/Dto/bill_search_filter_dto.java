package com.example.new_tenant_management_system.Dto;

import lombok.Data;

@Data
public class bill_search_filter_dto {

    private Long billId;
    private String month;           // e.g. "2026-04"
    private String billStatus;      // SENT, PAID, OVERDUE
    private String paymentStatus;   // PENDING, SUCCESS

    private Long tenantId;          // landlord only
}