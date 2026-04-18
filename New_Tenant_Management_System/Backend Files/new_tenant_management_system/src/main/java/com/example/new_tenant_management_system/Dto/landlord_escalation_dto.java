package com.example.new_tenant_management_system.Dto;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import com.example.new_tenant_management_system.Entity.landlord_entity;
import lombok.Data;

@Data
public class landlord_escalation_dto {

    // Landlord details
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
    private String landlord_code;

    // Timeline
    private LocalDateTime created_at;
    private LocalDateTime escalated_at;
    private long days_since_application;
    private long days_since_escalation;

    // Escalation details
    private String escalation_reason;
    private String approved_by; // which admin was supposed to review

    public landlord_escalation_dto(landlord_entity landlord) {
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
        this.landlord_code = landlord.getLandlord_code();
        this.created_at = landlord.getCreated_at();
        this.escalated_at = landlord.getEscalated_at();
        this.escalation_reason = landlord.getEscalation_reason();
        this.approved_by = landlord.getApproved_by();

        // Auto calculate days elapsed
        if (landlord.getCreated_at() != null) {
            this.days_since_application = ChronoUnit.DAYS.between(
                    landlord.getCreated_at(), LocalDateTime.now());
        }
        if (landlord.getEscalated_at() != null) {
            this.days_since_escalation = ChronoUnit.DAYS.between(
                    landlord.getEscalated_at(), LocalDateTime.now());
        }
    }
}

