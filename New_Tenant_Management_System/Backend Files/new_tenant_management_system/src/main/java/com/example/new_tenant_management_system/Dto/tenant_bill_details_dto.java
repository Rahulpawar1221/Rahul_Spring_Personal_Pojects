package com.example.new_tenant_management_system.Dto;

import java.time.LocalDateTime;
import java.util.List;

import lombok.Data;

@Data
public class tenant_bill_details_dto {

    private Long billId;
    private String month;
    private Double totalAmount;
    private String status;
    private LocalDateTime dueDate;

    private List<bill_item_dto> items;
}