package com.example.new_tenant_management_system.Dto;

import java.time.LocalDateTime;

import lombok.Data;

@Data
public class tenant_bill_summary_dto {

    private Long billId;
    private String month;
    private Double totalAmount;
    private String billStatus;
    private String paymentStatus;
    private LocalDateTime dueDate;
}