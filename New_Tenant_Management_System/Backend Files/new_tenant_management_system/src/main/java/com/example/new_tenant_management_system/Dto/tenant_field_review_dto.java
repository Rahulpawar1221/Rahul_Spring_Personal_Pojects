package com.example.new_tenant_management_system.Dto;

import java.util.List;
import lombok.Data;

@Data
public class tenant_field_review_dto {
    // List of field names landlord is rejecting
    // e.g. ["pan_number", "aadhar_number"]
    // Empty list means all fields approved
    private List<String> rejected_fields;
}