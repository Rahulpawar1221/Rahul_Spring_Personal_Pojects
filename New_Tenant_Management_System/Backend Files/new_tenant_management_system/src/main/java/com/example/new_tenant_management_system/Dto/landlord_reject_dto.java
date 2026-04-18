package com.example.new_tenant_management_system.Dto;

import java.util.List;

import lombok.Data;

@Data
public class landlord_reject_dto {

    // Admin writes overall rejection reason message
    private String rejected_reason;

    // Admin selects which specific fields are invalid
    // e.g. ["aadhar_number", "pan_number"]
    private List<String> rejected_fields;
}
