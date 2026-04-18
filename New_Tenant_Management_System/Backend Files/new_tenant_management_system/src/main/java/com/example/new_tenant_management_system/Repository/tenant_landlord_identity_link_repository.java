package com.example.new_tenant_management_system.Repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.new_tenant_management_system.Entity.tenant_landlord_identity_link;

@Repository
public interface tenant_landlord_identity_link_repository
        extends JpaRepository<tenant_landlord_identity_link, Long> {

    Optional<tenant_landlord_identity_link> findByAadharNumber(String aadhar);

    Optional<tenant_landlord_identity_link> findByPanNumber(String pan);

    Optional<tenant_landlord_identity_link> findByTenantUsername(String username);

    void deleteByTenantUsername(String username);
}
