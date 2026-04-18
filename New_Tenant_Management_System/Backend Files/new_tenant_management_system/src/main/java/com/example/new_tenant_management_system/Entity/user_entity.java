package com.example.new_tenant_management_system.Entity;

import java.time.LocalDateTime;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Data;

@Data
@Entity
public class user_entity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Nullable until registration is completed
    @Column(name = "username", unique = true)
    private String username;

    // Nullable until registration is completed
    @Column(name = "password")
    private String password;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    private Roles role;

    // Step 1 complete — email OTP verified
    @Column(name = "is_email_verified", nullable = false)
    private boolean email_verified = false;

    // Step 2 complete — username + password set
    @Column(name = "is_registration_completed", nullable = false)
    private boolean registration_completed = false;

    // Keep for backward compatibility with existing code
    @Column(name = "is_verified", nullable = false)
    private boolean verified = false;

    @Column(name = "otp")
    private String otp;

    @Column(name = "otp_expiry")
    private LocalDateTime otp_expiry;

    // Tracks how many times OTP was resent — max 3
    @Column(name = "otp_resend_count", nullable = false)
    private Integer otp_resend_count = 0;
    
    @Column(name = "otp_attempt_count")
    private Integer otp_attempt_count = 0;
    
    @Column(name = "password_reset_used")
    private Boolean password_reset_used = false;

    @Column(name = "created_at")
    private LocalDateTime created_at;
    
    @Column(name = "registration_token")
    private String registration_token;

    @Column(name = "registration_token_expiry")
    private LocalDateTime registration_token_expiry;

    @Column(name = "otp_block_until")
    private LocalDateTime otp_block_until;
    
    @Column(name = "register_landlord_token")
    private String registerLandlordToken;

    @Column(name = "register_landlord_token_expiry")
    private LocalDateTime registerLandlordTokenExpiry;

    @Column(name = "submit_landlord_details_token")
    private String submitLandlordDetailsToken;

    @Column(name = "submit_landlord_details_token_expiry")
    private LocalDateTime submitLandlordDetailsTokenExpiry;
}