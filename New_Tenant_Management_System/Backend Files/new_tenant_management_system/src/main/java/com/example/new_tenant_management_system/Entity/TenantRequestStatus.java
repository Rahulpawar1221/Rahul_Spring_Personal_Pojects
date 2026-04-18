package com.example.new_tenant_management_system.Entity;

public enum TenantRequestStatus {
	PENDING,
	APPROVED,
	ESCALATED,
	
    FIELDS_REJECTED,
    ALL_FIELDS_APPROVED,
    
    TERMS_PENDING,
    TERMS_PARTIALLY_ACCEPTED,
    
    VACATE_REQUESTED,
    APPLICATION_WITHDRAWN,
    FREE_TO_APPLY
}
