package com.example.new_tenant_management_system.Dto;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import com.example.new_tenant_management_system.Entity.tenant_entity;
import com.example.new_tenant_management_system.Entity.landlord_entity;
import lombok.Data;

@Data
public class admin_escalation_dto {

    // Tenant details
    private String tenant_username;
    private String tenant_full_name;
    private String tenant_email;
    private String tenant_phone_number;
    private String tenant_permanent_address;
    private String tenant_permanent_city;
    private String tenant_permanent_state;
    private String tenant_permanent_pincode;

    // Landlord details
    private String landlord_code;
    private String landlord_name;
    private String landlord_email;
    private String landlord_phone_number;
    private String landlord_property_address;
    private String landlord_city;
    private String landlord_state;

    // Timeline
    private LocalDateTime vacate_requested_at;
    private LocalDateTime escalated_at;
    private long days_since_vacate_request;
    private long days_since_escalation;

    // Escalation reason
    private String escalation_reason;

    public admin_escalation_dto(tenant_entity tenant, landlord_entity landlord) {

        // Tenant details
        this.tenant_username = tenant.getUsername();
        this.tenant_full_name = tenant.getFull_name();
        this.tenant_email = tenant.getEmail();
        this.tenant_phone_number = tenant.getPhone_number();
        this.tenant_permanent_address = tenant.getPermanent_address();
        this.tenant_permanent_city = tenant.getPermanent_city();
        this.tenant_permanent_state = tenant.getPermanent_state();
        this.tenant_permanent_pincode = tenant.getPermanent_pincode();

        // Landlord details
        this.landlord_code = tenant.getLandlord_code();
        this.landlord_name = (landlord != null) ? landlord.getFull_name() : "Unknown";
        this.landlord_email = (landlord != null) ? landlord.getEmail() : "Unknown";
        this.landlord_phone_number = (landlord != null) ? landlord.getPhone_number() : "Unknown";
        this.landlord_property_address = (landlord != null) ? landlord.getProperty_address() : "Unknown";
        this.landlord_city = (landlord != null) ? landlord.getCity() : "Unknown";
        this.landlord_state = (landlord != null) ? landlord.getState() : "Unknown";

        // Timeline
        this.vacate_requested_at = tenant.getVacate_requested_at();
        this.escalated_at = tenant.getEscalated_at();
        this.escalation_reason = tenant.getEscalation_reason();

        // Auto calculate days elapsed
        if (tenant.getVacate_requested_at() != null) {
            this.days_since_vacate_request = ChronoUnit.DAYS.between(
                    tenant.getVacate_requested_at(), LocalDateTime.now());
        }
        if (tenant.getEscalated_at() != null) {
            this.days_since_escalation = ChronoUnit.DAYS.between(
                    tenant.getEscalated_at(), LocalDateTime.now());
        }
    }
}
