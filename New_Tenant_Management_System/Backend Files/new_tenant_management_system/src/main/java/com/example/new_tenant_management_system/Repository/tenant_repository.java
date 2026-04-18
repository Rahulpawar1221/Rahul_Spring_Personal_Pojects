package com.example.new_tenant_management_system.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.new_tenant_management_system.Entity.TenantRequestStatus;
import com.example.new_tenant_management_system.Entity.tenant_entity;

@Repository
public interface tenant_repository extends JpaRepository<tenant_entity, Long> {

    Optional<tenant_entity> findByUsername(String username);
    Optional<tenant_entity> findByEmail(String email);
    boolean existsByUsername(String username);
    
    
    @Query("""
            SELECT t FROM tenant_entity t WHERE t.landlord_code = :landlordCode AND (t.email = :email OR t.username = :username)""")
    Optional<tenant_entity> findDuplicateTenant(@Param("email") String email,@Param("username") String username,@Param("landlordCode") String landlordCode);


    // All tenants under a specific landlord code with a given status
    @Query("SELECT t FROM tenant_entity t WHERE t.landlord_code = :landlordCode AND t.request_status = :status")
    List<tenant_entity> findByLandlordCodeAndStatus(
        @Param("landlordCode") String landlordCode,
        @Param("status") TenantRequestStatus status
    );

    // All tenants under a specific landlord code regardless of status
    @Query("SELECT t FROM tenant_entity t WHERE t.landlord_code = :landlordCode")
    List<tenant_entity> findAllByLandlordCode(@Param("landlordCode") String landlordCode);
    
    
    @Query("SELECT t FROM tenant_entity t WHERE t.username = :username AND t.request_status NOT IN ('FREE_TO_APPLY', 'APPLICATION_WITHDRAWN')")
    Optional<tenant_entity> findActiveTenant(@Param("username") String username);
    // Auto-cancel PENDING requests older than 1 day
    @Modifying
    @Query("UPDATE tenant_entity t SET t.request_status = 'FREE_TO_APPLY', t.cancelled_at = :now " +
           "WHERE t.request_status = 'PENDING' AND t.requested_at < :cutoff")
    void autoCancelExpiredPendingRequests(
        @Param("cutoff") LocalDateTime cutoff,
        @Param("now") LocalDateTime now
    );

    // Auto-cancel TERMS_PENDING requests older than 1 day
 // Auto-cancel TERMS_PENDING and TERMS_PARTIALLY_ACCEPTED requests after 3 days
    @Modifying
    @Query("UPDATE tenant_entity t SET t.request_status = 'FREE_TO_APPLY', t.cancelled_at = :now " +
           "WHERE t.request_status IN ('TERMS_PENDING', 'TERMS_PARTIALLY_ACCEPTED') " +
           "AND t.tc_response_deadline < :now")
    void autoCancelExpiredTcRequests(
        @Param("now") LocalDateTime now
    );
    
    @Query("SELECT t FROM tenant_entity t WHERE t.request_status = :status")
    List<tenant_entity> findByRequestStatus(
        @Param("status") TenantRequestStatus status
    );
    
    
 // Fetch tenants under a landlord for multiple statuses
    @Query("""
        SELECT t FROM tenant_entity t 
        WHERE t.landlord_code = :landlordCode 
        AND t.request_status IN :statuses
    """)
    List<tenant_entity> findByLandlordCodeAndStatusIn(
        @Param("landlordCode") String landlordCode,
        @Param("statuses") List<TenantRequestStatus> statuses
    );
}
