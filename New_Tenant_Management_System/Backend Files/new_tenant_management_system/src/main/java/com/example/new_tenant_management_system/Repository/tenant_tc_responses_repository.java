package com.example.new_tenant_management_system.Repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.new_tenant_management_system.Entity.TermStatus;
import com.example.new_tenant_management_system.Entity.tenant_tc_responses;

@Repository
public interface tenant_tc_responses_repository
        extends JpaRepository<tenant_tc_responses, Long> {

    // Get all terms for a specific tenant
    @Query("SELECT t FROM tenant_tc_responses t WHERE t.tenant.username = :username ORDER BY t.term_number ASC")
    List<tenant_tc_responses> findAllByTenantUsername(@Param("username") String username);

    // Get terms by status for a tenant
    @Query("SELECT t FROM tenant_tc_responses t WHERE t.tenant.username = :username AND t.term_status = :status ORDER BY t.term_number ASC")
    List<tenant_tc_responses> findByTenantUsernameAndStatus(
        @Param("username") String username,
        @Param("status") TermStatus status
    );
    
    @Query("SELECT t FROM tenant_tc_responses t WHERE t.tenant.username = :username AND t.landlord_code = :landlordCode")
    List<tenant_tc_responses> findByTenantUsernameAndLandlordCode(
        @Param("username") String username,
        @Param("landlordCode") String landlordCode
    );

    @Query("SELECT COUNT(t) FROM tenant_tc_responses t " +
           "WHERE t.tenant.username = :username " +
           "AND t.landlord_code = :landlordCode " +
           "AND t.term_status != :status")
    long countNotAcceptedTermsByLandlordCode(
        @Param("username") String username,
        @Param("landlordCode") String landlordCode,
        @Param("status") TermStatus status
    );
    
    @Query("SELECT t FROM tenant_tc_responses t " +
           "WHERE t.tenant.username = :username " +
           "AND t.landlord_code = :landlordCode " +
           "ORDER BY t.term_number ASC")
    List<tenant_tc_responses> findAllByTenantAndLandlord(
        @Param("username") String username,
        @Param("landlordCode") String landlordCode
    );
    
    // Check if any terms are still rejected or pending for a tenant
    @Query("SELECT COUNT(t) FROM tenant_tc_responses t WHERE t.tenant.username = :username AND t.term_status IN ('REJECTED', 'PENDING')")
    long countPendingOrRejectedTerms(@Param("username") String username);

    // Check if all terms are accepted
    @Query("SELECT COUNT(t) FROM tenant_tc_responses t WHERE t.tenant.username = :username AND t.term_status != 'ACCEPTED'")
    long countNotAcceptedTerms(@Param("username") String username);
    
    // Delete all tc responses for a tenant
    @Modifying
    @Query("DELETE FROM tenant_tc_responses t WHERE t.tenant.username = :username")
    void deleteAllByTenantUsername(@Param("username") String username);

    // Check if tenant already has tc responses
    @Query("SELECT COUNT(t) > 0 FROM tenant_tc_responses t WHERE t.tenant.username = :username")
    boolean existsByTenantUsername(@Param("username") String username);
    
    @Modifying
    @Query("DELETE FROM tenant_tc_responses t WHERE t.tenant.username = :username AND t.landlord_code = :landlordCode")
    void deleteByTenantUsernameAndLandlordCode(
        @Param("username") String username,
        @Param("landlordCode") String landlordCode
    );
}
