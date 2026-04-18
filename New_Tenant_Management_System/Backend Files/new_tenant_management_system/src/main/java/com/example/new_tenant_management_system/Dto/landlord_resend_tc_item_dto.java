package com.example.new_tenant_management_system.Dto;


import com.example.new_tenant_management_system.Enums.TermType;

import lombok.Data;

@Data
public class landlord_resend_tc_item_dto {

    private Integer term_number;   // must match rejected term

    private String term_text;      // updated text (for TNC + BILLING key)

    private Double value;          // 🔥 ONLY used for BILLING

    private TermType term_type;    // 🔥 REQUIRED to distinguish BILLING vs TNC
}