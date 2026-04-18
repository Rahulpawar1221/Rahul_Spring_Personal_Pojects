package com.example.new_tenant_management_system.Dto;

import java.time.LocalDateTime;
import com.example.new_tenant_management_system.Entity.TenantRequestStatus;
import com.example.new_tenant_management_system.Entity.tenant_entity;
import com.example.new_tenant_management_system.Entity.user_entity;
import lombok.Data;

@Data
public class tenant_profile_dto {

    // Always available — from user_entity
    private String username;
    private String email;

    // From tenant_entity — null if not yet registered to landlord
    private String full_name;
    private String phone_number;
    private String aadhar_number;
    private String pan_number;
    private String permanent_address;
    private String permanent_city;
    private String permanent_state;
    private String permanent_pincode;

    // Landlord filled — view only
    private String landlord_code;
    private String current_address;
    private LocalDateTime lease_start_date;
    private LocalDateTime lease_end_date;
    private String terms_conditions_snapshot;
    private TenantRequestStatus request_status;

    // Constructor — tenant not yet registered to any landlord
    public tenant_profile_dto(user_entity user) {
        this.username = user.getUsername();
        this.email = user.getEmail();
    }

    // Constructor — tenant has registered to landlord at some point
    public tenant_profile_dto(user_entity user, tenant_entity tenant) {
        this.username = user.getUsername();
        this.email = user.getEmail();
        this.full_name = tenant.getFull_name();
        this.phone_number = tenant.getPhone_number();
        this.aadhar_number = tenant.getAadhar_number();
        this.pan_number = tenant.getPan_number();
        this.permanent_address = tenant.getPermanent_address();
        this.permanent_city = tenant.getPermanent_city();
        this.permanent_state = tenant.getPermanent_state();
        this.permanent_pincode = tenant.getPermanent_pincode();
        this.landlord_code = tenant.getLandlord_code();
        this.current_address = tenant.getCurrent_address();
        this.lease_start_date = tenant.getLease_start_date();
        this.lease_end_date = tenant.getLease_end_date();
        this.terms_conditions_snapshot = tenant.getTerms_conditions_snapshot();
        this.request_status = tenant.getRequest_status();
    }
}