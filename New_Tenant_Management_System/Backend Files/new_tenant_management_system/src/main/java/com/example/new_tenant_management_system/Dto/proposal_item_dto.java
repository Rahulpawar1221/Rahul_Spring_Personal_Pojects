package com.example.new_tenant_management_system.Dto;

import com.example.new_tenant_management_system.Enums.TermType;

import lombok.Data;

@Data
public class proposal_item_dto {

    private Integer term_number;

    private String term_text;

    private TermType term_type; // TNC or BILLING

    private Double value; // Only for billing
}