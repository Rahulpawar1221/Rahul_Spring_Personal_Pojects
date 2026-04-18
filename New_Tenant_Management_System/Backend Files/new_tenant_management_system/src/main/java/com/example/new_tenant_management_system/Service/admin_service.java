package com.example.new_tenant_management_system.Service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.new_tenant_management_system.Dto.landlord_response_dto;
import com.example.new_tenant_management_system.Entity.LandlordApprovalStatus;
import com.example.new_tenant_management_system.Entity.landlord_entity;
import com.example.new_tenant_management_system.Repository.landlord_repository;
import com.example.new_tenant_management_system.Repository.tenant_repository;

import com.example.new_tenant_management_system.Dto.admin_escalation_dto;
import com.example.new_tenant_management_system.Entity.TenantRequestStatus;
import com.example.new_tenant_management_system.Entity.tenant_entity;
import java.util.stream.Collectors;

@Service
public class admin_service {

    @Autowired
    private landlord_repository landlordRepository;

    @Autowired
    private landlord_service landlordService;

    @Autowired
    private tenant_repository tenantRepository;

    @Autowired
    private tenant_service tenantService;
// ===================== GET ALL PENDING LANDLORDS =====================
    public List<landlord_response_dto> getPendingLandlords() {
        List<landlord_entity> pendingLandlords = landlordRepository.findByApprovalStatus(LandlordApprovalStatus.PENDING);
        return pendingLandlords.stream()
                .map(landlord_response_dto::new)
                .collect(Collectors.toList());
    }

// ===================== GET ALL APPROVED LANDLORDS =====================
    public List<landlord_response_dto> getApprovedLandlords() {
        List<landlord_entity> approvedLandlords = landlordRepository.findByApprovalStatus(LandlordApprovalStatus.APPROVED);
        return approvedLandlords.stream()
                .map(landlord_response_dto::new)
                .collect(Collectors.toList());
    }

// ===================== GET ALL REJECTED LANDLORDS =====================
    public List<landlord_response_dto> getRejectedLandlords() {
        List<landlord_entity> rejectedLandlords = landlordRepository.findByApprovalStatus(LandlordApprovalStatus.REJECTED);
        return rejectedLandlords.stream()
                .map(landlord_response_dto::new)
                .collect(Collectors.toList());
    }

// ===================== GET SPECIFIC LANDLORD DETAILS =====================
    public landlord_response_dto getLandlordDetails(String username) {
        landlord_entity landlord = landlordRepository.findByUsername(username).orElse(null);
        if (landlord == null) return null;
        return new landlord_response_dto(landlord);
    }

// ===================== APPROVE LANDLORD =====================
    public String approveLandlord(String username, String approvedBy) {
        return landlordService.approveLandlord(username, approvedBy);
    }

// ===================== REJECT LANDLORD =====================
    public String rejectLandlord(String username, String reason,
                                  List<String> rejectedFields, String rejectedBy) {
        return landlordService.rejectLandlord(username, reason, rejectedFields, rejectedBy);
    }
    
 // ===================== GET ALL ESCALATED TENANTS =====================
    public List<admin_escalation_dto> getEscalatedTenants() {

        List<tenant_entity> escalatedTenants = tenantRepository
                .findByRequestStatus(TenantRequestStatus.ESCALATED);

        return escalatedTenants.stream().map(tenant -> {
            landlord_entity landlord = null;
            if (tenant.getLandlord_code() != null) {
                landlord = landlordRepository
                        .findByLandlordCode(tenant.getLandlord_code()).orElse(null);
            }
            return new admin_escalation_dto(tenant, landlord);
        }).collect(Collectors.toList());
    }

// ===================== DETACH TENANT (Admin) =====================
    @Transactional
    public String detachTenant(String tenantUsername, String adminUsername) {

        tenant_entity tenant = tenantRepository.findByUsername(tenantUsername).orElse(null);
        if (tenant == null) return "TENANT_NOT_FOUND";
        if (tenant.getRequest_status() != TenantRequestStatus.ESCALATED)
            return "NOT_ESCALATED";

        landlord_entity landlord = null;
        if (tenant.getLandlord_code() != null) {
            landlord = landlordRepository
                    .findByLandlordCode(tenant.getLandlord_code()).orElse(null);
        }

        String tenantEmail = tenant.getEmail();
        String tenantUsernameStr = tenant.getUsername();
        String tenantFullName = tenant.getFull_name();
        String landlordName = (landlord != null) ? landlord.getFull_name() : "your landlord";
        
        

        // Clear all landlord fields — keep personal data
        tenantService.clearTenantLandlordFields(tenant);
        tenant.setEscalation_reason(null);
        tenant.setEscalated_at(null);
        tenantRepository.save(tenant);

        // Email tenant
        tenantService.sendForcedDetachmentEmailToTenant(
                tenantEmail, tenantUsernameStr, landlordName, adminUsername);

        // Email landlord
        if (landlord != null) {
            tenantService.sendForcedDetachmentEmailToLandlord(
                    landlord.getEmail(), landlord.getFull_name(),
                    tenantUsernameStr, tenantFullName, adminUsername);
        }

        return "TENANT_DETACHED";
    }
}