package com.example.new_tenant_management_system.Dto;

import java.util.List;

import lombok.Data;

@Data
public class landlord_send_tc_dto {
    //private String terms_conditions;
	
	// Ordered list of term strings
    // e.g. ["Rent due on 1st of every month", "No pets allowed", ...]
    private List<String> terms;
}