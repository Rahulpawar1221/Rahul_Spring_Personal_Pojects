package com.example.new_tenant_management_system.Repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.new_tenant_management_system.Entity.electricity_reading_entity;

@Repository
public interface electricity_reading_repository extends JpaRepository<electricity_reading_entity, Long> {

	Optional<electricity_reading_entity> 
	findTopByTenantIdOrderByReadingDateDesc(Long tenantId);
	
	void deleteByTenantId(Long tenantId);
}