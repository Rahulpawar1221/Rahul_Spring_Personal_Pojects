package com.example.new_tenant_management_system.Dto;

import com.example.new_tenant_management_system.Entity.TermStatus;
import com.example.new_tenant_management_system.Entity.tenant_tc_responses;
import lombok.Data;

@Data
public class tenant_tc_status_dto {
    private Integer term_number;
    private String term_text;
    private TermStatus term_status;

    public tenant_tc_status_dto(tenant_tc_responses response) {
        this.term_number = response.getTerm_number();
        this.term_text = response.getTerm_text();
        this.term_status = response.getTerm_status();
    }
}