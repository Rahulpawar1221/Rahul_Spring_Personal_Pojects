package com.example.new_tenant_management_system.Entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;
import lombok.Data;

import com.example.new_tenant_management_system.Enums.TenantType;
import com.example.new_tenant_management_system.Enums.BillingType;

@Data
@Entity
@Table(name = "tenant_entity")
public class tenant_entity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ===== Copied from user_entity on request submission =====
    @Column(name = "username", nullable = false, unique = true)
    private String username;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private user_entity user;

    @Version
    private Long version;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private Roles role = Roles.TENANT;

    // ===== Tenant fills during Register to Landlord =====
    @Column(name = "full_name")
    private String full_name;

    @Column(name = "phone_number")
    private String phone_number;

    @Column(name = "aadhar_number")
    private String aadhar_number;

    @Column(name = "pan_number")
    private String pan_number;

    @Column(name = "permanent_address")
    private String permanent_address;

    @Column(name = "permanent_city")
    private String permanent_city;

    @Column(name = "permanent_state")
    private String permanent_state;

    @Column(name = "permanent_pincode")
    private String permanent_pincode;

    // Landlord code entered by tenant to connect to specific landlord
    @Column(name = "landlord_code")
    private String landlord_code;

    // ===== Request tracking =====
    @Enumerated(EnumType.STRING)
    @Column(name = "request_status")
    private TenantRequestStatus request_status;

    @Column(name = "requested_at")
    private LocalDateTime requested_at;

    // Comma separated rejected field names
    // e.g. "pan_number,aadhar_number"
    @Column(name = "rejected_fields")
    private String rejected_fields;

    // Combined hardcoded rejection messages
    @Column(name = "rejected_reasons", columnDefinition = "TEXT")
    private String rejected_reasons;

    @Column(name = "rejected_at")
    private LocalDateTime rejected_at;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelled_at;

    // ===== T&C tracking =====
    // Snapshot of T&C tenant agreed to — frozen at approval time
    @Column(name = "terms_conditions_snapshot", columnDefinition = "TEXT")
    private String terms_conditions_snapshot;
    
    @Column(name = "billing_details_snapshot", columnDefinition = "TEXT")
    private String billing_details_snapshot;

//    @Column(name = "terms_sent_at")
//    private LocalDateTime terms_sent_at;

    // ===== Landlord fills after approval =====
    @Column(name = "current_address")
    private String current_address;

    @Column(name = "lease_start_date")
    private LocalDateTime lease_start_date;

    @Column(name = "lease_end_date")
    private LocalDateTime lease_end_date;

    @Column(name = "monthly_rent")
    private Double monthly_rent;

    @Column(name = "approved_at")
    private LocalDateTime approved_at;

    @Column(name = "approved_by")
    private String approved_by;
    
    @Column(name = "vacate_requested_at")
    private LocalDateTime vacate_requested_at;
    
 // Deadline for tenant to respond to T&C — 3 days from each send/resend
    @Column(name = "tc_response_deadline")
    private LocalDateTime tc_response_deadline;
    
    @Column(name = "escalation_reason", columnDefinition = "TEXT")
    private String escalation_reason;

    @Column(name = "escalated_at")
    private LocalDateTime escalated_at;
    
    @Column(name = "email_update_otp")
    private String email_update_otp;

    @Column(name = "email_update_otp_expiry")
    private LocalDateTime email_update_otp_expiry;

    @Column(name = "pending_email")
    private String pending_email;

    @Column(name = "email_update_otp_count")
    private Integer email_update_otp_count;

    @Column(name = "email_update_blocked_until")
    private LocalDateTime email_update_blocked_until;
    
    @Column(name = "reapply_count")
    private Integer reapply_count = 0;
    
    @Column(name = "tc_resend_count")
    private Integer tc_resend_count = 0;
    
 // ===== BILLING CONFIGURATION =====

    @Enumerated(EnumType.STRING)
    @Column(name = "tenant_type")
    private TenantType tenant_type;

    @Enumerated(EnumType.STRING)
    @Column(name = "billing_type")
    private BillingType billing_type;
    
    @Column(name = "billing_configured")
    private Boolean billing_configured = false;
    
 // ===== BILLING LIFECYCLE =====

    @Column(name = "billing_active")
    private Boolean billing_active = false;

    @Column(name = "billing_start_date")
    private LocalDateTime billing_start_date;

    @Column(name = "billing_activated_at")
    private LocalDateTime billing_activated_at;
    
    @Column(name = "initial_meter_reading")
    private Double initial_meter_reading;
}
