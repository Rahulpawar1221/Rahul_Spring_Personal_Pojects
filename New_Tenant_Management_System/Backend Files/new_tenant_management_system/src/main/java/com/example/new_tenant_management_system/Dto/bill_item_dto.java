package com.example.new_tenant_management_system.Dto;

import lombok.Data;

@Data
public class bill_item_dto {

    private String type;
    private String description;
    private Double quantity;
    private Double unitPrice;
    private Double amount;
    private Double unitsConsumed;
}
