package com.example.new_tenant_management_system.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.new_tenant_management_system.Entity.user_entity;

import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import com.example.new_tenant_management_system.Entity.user_entity;

@Repository
public interface user_repository extends JpaRepository<user_entity, Long> {

    Optional<user_entity> findByUsername(String username);
    Optional<user_entity> findByEmail(String email);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    Optional<user_entity> findByRegisterLandlordToken(String token);
    Optional<user_entity> findBySubmitLandlordDetailsToken(String token);

    @Modifying
    @Query("DELETE FROM user_entity u WHERE u.email_verified = false AND u.created_at < :cutoff")
    void deleteUnverifiedUsers(@Param("cutoff") LocalDateTime cutoff);

    @Modifying
    @Query("DELETE FROM user_entity u WHERE u.email_verified = true AND u.registration_completed = false AND u.created_at < :cutoff")
    void deleteIncompleteRegistrations(@Param("cutoff") LocalDateTime cutoff);

    @Modifying
    @Query("UPDATE user_entity u SET u.otp = null, u.otp_expiry = null WHERE u.verified = true AND u.otp_expiry IS NOT NULL AND u.otp_expiry < :now")
    void clearExpiredForgotPasswordOtps(@Param("now") LocalDateTime now);

    // Clear used registration tokens
    @Modifying
    @Query("""
        UPDATE user_entity u 
        SET u.registration_token = null, 
            u.registration_token_expiry = null,
            u.submitLandlordDetailsToken = null,
            u.submitLandlordDetailsTokenExpiry = null
        WHERE u.registration_completed = true
    """)
    void clearUsedRegistrationTokens();
    
    @Modifying
    @Query("""
    UPDATE user_entity u SET u.otp = null, u.otp_expiry = null WHERE u.otp_expiry < :now AND u.email_verified = false""")
    void clearExpiredRegistrationOtps(LocalDateTime now);
}