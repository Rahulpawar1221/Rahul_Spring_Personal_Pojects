package com.example.new_tenant_management_system.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.new_tenant_management_system.Entity.LandlordApprovalStatus;
import com.example.new_tenant_management_system.Entity.landlord_entity;
import com.example.new_tenant_management_system.Entity.user_entity;

@Repository
public interface landlord_repository extends JpaRepository<landlord_entity, Long> {

    Optional<landlord_entity> findByUsername(String username);
    
    Optional<landlord_entity> findByUser(user_entity user);

    Optional<landlord_entity> findByEmail(String email);

    Optional<landlord_entity> findByUsernameOrEmail(String username, String email); 
    
    boolean existsByUsername(String username);

    boolean existsByEmail(String email);
    
    @Query("SELECT l FROM landlord_entity l WHERE l.landlord_code = :landlordCode")
    Optional<landlord_entity> findByLandlordCode(@Param("landlordCode") String landlordCode);
    
    // Fixed — using @Query instead of derived method to avoid underscore parsing issue
    @Query("SELECT l FROM landlord_entity l WHERE l.approval_status = :status")
    List<landlord_entity> findByApprovalStatus(@Param("status") LandlordApprovalStatus status);

    // Deletes unverified landlords after 15 mins
    @Modifying
    @Query("DELETE FROM landlord_entity l WHERE l.verified = false AND l.created_at < :cutoff")
    void deleteExpiredUnverifiedLandlords(LocalDateTime cutoff);

    // Deletes rejected landlords who didn't re-apply within 3 days
    @Modifying
    @Query("DELETE FROM landlord_entity l WHERE l.approval_status = 'REJECTED' AND l.rejected_at < :cutoff")
    void deleteExpiredRejectedLandlords(LocalDateTime cutoff);
    
 // Find abandoned landlords — verified but personal details never filled
 // Used by scheduler to clean up after 7 days
 @Query("SELECT l FROM landlord_entity l WHERE l.full_name IS NULL AND l.created_at < :cutoff")
 List<landlord_entity> findAbandonedRegistrations(@Param("cutoff") LocalDateTime cutoff);
     
 @Query("SELECT l FROM landlord_entity l WHERE l.approval_status = :status")
 List<landlord_entity> findAllEscalatedLandlords(@Param("status") LandlordApprovalStatus status);
}
