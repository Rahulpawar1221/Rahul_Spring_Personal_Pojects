package com.example.new_tenant_management_system.Dto;

import java.time.LocalDateTime;
import java.util.List;

import com.example.new_tenant_management_system.Entity.LandlordApprovalStatus;
import com.example.new_tenant_management_system.Entity.landlord_entity;

import lombok.Data;

@Data
public class landlord_response_dto {

    private Long id;
    private String username;
    private String email;
    private String full_name;
    private String phone_number;
    private String aadhar_number;
    private String pan_number;
    private String property_address;
    private String city;
    private String state;
    private String pincode;
    private String property_type;
    private LandlordApprovalStatus approval_status;
    private String rejected_reason;
    private List<String> rejected_fields;
    private String approved_by;
    private String landlord_code;
    private LocalDateTime created_at;
    private LocalDateTime approved_at;
    private LocalDateTime rejected_at;

    public landlord_response_dto(landlord_entity landlord) {
        this.id = landlord.getId();
        this.username = landlord.getUsername();
        this.email = landlord.getEmail();
        this.full_name = landlord.getFull_name();
        this.phone_number = landlord.getPhone_number();
        this.aadhar_number = landlord.getAadhar_number();
        this.pan_number = landlord.getPan_number();
        this.property_address = landlord.getProperty_address();
        this.city = landlord.getCity();
        this.state = landlord.getState();
        this.pincode = landlord.getPincode();
        this.property_type = landlord.getProperty_type();
        this.approval_status = landlord.getApproval_status();
        this.rejected_reason = landlord.getRejected_reason();
        this.approved_by = landlord.getApproved_by();
        this.landlord_code = landlord.getLandlord_code();
        this.created_at = landlord.getCreated_at();
        this.approved_at = landlord.getApproved_at();
        this.rejected_at = landlord.getRejected_at();

        // Parse comma separated rejected_fields into List
        if (landlord.getRejected_fields() != null && !landlord.getRejected_fields().isBlank()) {
            this.rejected_fields = List.of(landlord.getRejected_fields().split(","));
        } else {
            this.rejected_fields = List.of();
        }
    }
}
