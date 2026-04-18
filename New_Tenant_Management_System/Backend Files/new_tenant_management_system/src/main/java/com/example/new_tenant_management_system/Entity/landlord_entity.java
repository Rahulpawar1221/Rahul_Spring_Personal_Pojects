package com.example.new_tenant_management_system.Entity;

import java.time.LocalDateTime;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Data;

@Data
@Entity
@Table(name = "landlord_entity")
public class landlord_entity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "username", nullable = false, unique = true)
    private String username;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "password", nullable = false)
    private String password;

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "user_id", nullable = false)
    private user_entity user;
    
    // Nullable until Screen 3
    @Column(name = "full_name")
    private String full_name;

    @Column(name = "phone_number")
    private String phone_number;

    @Column(name = "aadhar_number")
    private String aadhar_number;

    @Column(name = "pan_number")
    private String pan_number;

    @Column(name = "property_address")
    private String property_address;

    @Column(name = "city")
    private String city;

    @Column(name = "state")
    private String state;

    @Column(name = "pincode")
    private String pincode;

    @Column(name = "property_type")
    private String property_type;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private Roles role = Roles.LANDLORD;

    @Column(name = "is_verified", nullable = false)
    private boolean verified = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "approval_status", nullable = false)
    private LandlordApprovalStatus approval_status = LandlordApprovalStatus.PENDING;

    @Column(name = "rejected_reason")
    private String rejected_reason;

    @Column(name = "approved_by")
    private String approved_by;

    @Column(name = "landlord_code", unique = true)
    private String landlord_code;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime created_at;

    @Column(name = "approved_at")
    private LocalDateTime approved_at;

    // For 3-day rejection re-apply window tracking
    @Column(name = "rejected_at")
    private LocalDateTime rejected_at;
    
    // Stores comma separated rejected field names
    // e.g. "aadhar_number,pan_number"
    @Column(name = "rejected_fields")
    private String rejected_fields;
    
    @Column(name = "escalation_reason", columnDefinition = "TEXT")
    private String escalation_reason;

    @Column(name = "escalated_at")
    private LocalDateTime escalated_at;
}
