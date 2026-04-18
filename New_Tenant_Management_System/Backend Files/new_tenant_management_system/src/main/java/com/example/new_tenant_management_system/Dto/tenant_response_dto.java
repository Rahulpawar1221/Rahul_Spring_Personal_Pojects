package com.example.new_tenant_management_system.Dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import com.example.new_tenant_management_system.Entity.TenantRequestStatus;
import com.example.new_tenant_management_system.Entity.tenant_entity;
import com.example.new_tenant_management_system.Entity.tenant_tc_responses;

import lombok.Data;

@Data
public class tenant_response_dto {
    private Long id;
    private String username;
    private String email;
    private String full_name;
    private String phone_number;
    private String aadhar_number;
    private String pan_number;
    private String permanent_address;
    private String permanent_city;
    private String permanent_state;
    private String permanent_pincode;
    private String landlord_code;
    private TenantRequestStatus request_status;
    private List<String> rejected_fields;
    private String rejected_reasons;
    private LocalDateTime requested_at;
    private LocalDateTime approved_at;
    private String approved_by;
    private LocalDateTime rejected_at;
    private LocalDateTime cancelled_at;
    private String current_address;
    private LocalDateTime lease_start_date;
    private LocalDateTime lease_end_date;
    private Double monthly_rent;
    private LocalDateTime vacate_requested_at;
    
    private List<tenant_tc_status_dto> tc_terms;
    private LocalDateTime tc_response_deadline;

    public tenant_response_dto(tenant_entity tenant) {
        this.id = tenant.getId();
        this.username = tenant.getUsername();
        this.email = tenant.getEmail();
        this.full_name = tenant.getFull_name();
        this.phone_number = tenant.getPhone_number();
        this.aadhar_number = tenant.getAadhar_number();
        this.pan_number = tenant.getPan_number();
        this.permanent_address = tenant.getPermanent_address();
        this.permanent_city = tenant.getPermanent_city();
        this.permanent_state = tenant.getPermanent_state();
        this.permanent_pincode = tenant.getPermanent_pincode();
        this.landlord_code = tenant.getLandlord_code();
        this.request_status = tenant.getRequest_status();
        this.rejected_reasons = tenant.getRejected_reasons();
        this.requested_at = tenant.getRequested_at();
        this.approved_at = tenant.getApproved_at();
        this.approved_by = tenant.getApproved_by();
        this.rejected_at = tenant.getRejected_at();
        this.cancelled_at = tenant.getCancelled_at();
        this.current_address = tenant.getCurrent_address();
        this.lease_start_date = tenant.getLease_start_date();
        this.lease_end_date = tenant.getLease_end_date();
        this.monthly_rent = tenant.getMonthly_rent();
        this.vacate_requested_at = tenant.getVacate_requested_at();
        this.tc_response_deadline = tenant.getTc_response_deadline();

        if (tenant.getRejected_fields() != null && !tenant.getRejected_fields().isBlank()) {
            this.rejected_fields = List.of(tenant.getRejected_fields().split(","));
        } else {
            this.rejected_fields = List.of();
        }
    }
    
 // Constructor with TC terms — for landlord viewing T&C status
    public tenant_response_dto(tenant_entity tenant, List<tenant_tc_responses> tcResponses) {
        this(tenant);
        this.tc_terms = tcResponses.stream()
                .map(tenant_tc_status_dto::new)
                .collect(Collectors.toList());
        this.tc_response_deadline = tenant.getTc_response_deadline();
    }
}