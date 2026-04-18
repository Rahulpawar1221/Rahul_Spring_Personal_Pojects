package com.example.new_tenant_management_system.Dto;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.example.new_tenant_management_system.Entity.TenantRequestStatus;
import com.example.new_tenant_management_system.Entity.tenant_entity;
import com.example.new_tenant_management_system.Entity.tenant_tc_responses;
import lombok.Data;

@Data
public class tenant_track_dto {
	
    private String username;
    private String full_name;
    private String phone_number;
    private String landlord_code;
    private TenantRequestStatus request_status;

    private Map<String, String> field_status;
    // Shown when FIELDS_REJECTED
    private List<String> rejected_fields;
    private String rejected_reasons;

    // Shown when TERMS_PENDING or TERMS_PARTIALLY_ACCEPTED
    private List<tenant_tc_status_dto> tc_terms;
    private LocalDateTime tc_response_deadline;

    // Shown when APPROVED
    private String terms_conditions_snapshot;

    private LocalDateTime requested_at;
    private LocalDateTime approved_at;
    private LocalDateTime rejected_at;
    private LocalDateTime cancelled_at;
    private LocalDateTime vacate_requested_at;
    
    private String escalation_reason;
    private LocalDateTime escalated_at;

    // Constructor without TC terms — for non-TC states
    public tenant_track_dto(tenant_entity tenant) {

        this.username = tenant.getUsername();
        this.full_name = tenant.getFull_name();
        this.phone_number = tenant.getPhone_number();
        this.landlord_code = tenant.getLandlord_code();
        this.request_status = tenant.getRequest_status();
        this.rejected_reasons = tenant.getRejected_reasons();
        this.terms_conditions_snapshot = tenant.getTerms_conditions_snapshot();
        this.tc_response_deadline = tenant.getTc_response_deadline();
        this.requested_at = tenant.getRequested_at();
        this.approved_at = tenant.getApproved_at();
        this.rejected_at = tenant.getRejected_at();
        this.cancelled_at = tenant.getCancelled_at();
        this.vacate_requested_at = tenant.getVacate_requested_at();
        this.escalation_reason = tenant.getEscalation_reason();
        this.escalated_at = tenant.getEscalated_at();

        // Parse rejected fields
        List<String> rejectedFieldsList;
        if (tenant.getRejected_fields() != null && !tenant.getRejected_fields().isBlank()) {
            rejectedFieldsList = List.of(tenant.getRejected_fields().split(","));
        } else {
            rejectedFieldsList = List.of();
        }

        this.rejected_fields = rejectedFieldsList;

        // 🔥 BUILD FIELD STATUS MAP (IMPORTANT)
        Map<String, String> fieldStatusMap = new HashMap<>();

        List<String> allFields = List.of(
            "full_name",
            "phone_number",
            "aadhar_number",
            "pan_number",
            "permanent_address",
            "permanent_city",
            "permanent_state",
            "permanent_pincode"
        );

        for (String field : allFields) {

            if (tenant.getRequest_status() == TenantRequestStatus.PENDING) {
                fieldStatusMap.put(field, "PENDING");

            } else if (tenant.getRequest_status() == TenantRequestStatus.FIELDS_REJECTED) {

                if (rejectedFieldsList.contains(field)) {
                    fieldStatusMap.put(field, "REJECTED");
                } else {
                    fieldStatusMap.put(field, "APPROVED");
                }

            } else if (tenant.getRequest_status() == TenantRequestStatus.ALL_FIELDS_APPROVED
                    || tenant.getRequest_status() == TenantRequestStatus.TERMS_PENDING
                    || tenant.getRequest_status() == TenantRequestStatus.TERMS_PARTIALLY_ACCEPTED
                    || tenant.getRequest_status() == TenantRequestStatus.APPROVED) {

                fieldStatusMap.put(field, "APPROVED");

            } else {
                fieldStatusMap.put(field, "PENDING");
            }
        }

        this.field_status = fieldStatusMap;
    }

    // Constructor with TC terms — for TERMS_PENDING and TERMS_PARTIALLY_ACCEPTED states
    public tenant_track_dto(tenant_entity tenant, List<tenant_tc_responses> tcResponses) {
        this(tenant);
        this.tc_terms = tcResponses.stream()
                .map(tenant_tc_status_dto::new)
                .collect(Collectors.toList());
    }
}
