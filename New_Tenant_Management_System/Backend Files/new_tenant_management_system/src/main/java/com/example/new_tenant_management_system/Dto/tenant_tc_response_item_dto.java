package com.example.new_tenant_management_system.Dto;

import lombok.Data;

@Data
public class tenant_tc_response_item_dto {
    private Integer term_number;
    private boolean accepted; // true = ACCEPTED, false = REJECTED
}
