package com.example.new_tenant_management_system.Controllers;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.new_tenant_management_system.Dto.admin_escalation_dto;
import com.example.new_tenant_management_system.Dto.landlord_reject_dto;
import com.example.new_tenant_management_system.Dto.landlord_response_dto;
import com.example.new_tenant_management_system.Service.admin_service;

@RestController
@RequestMapping("/api/admin")
public class admin_controller {

    @Autowired
    private admin_service adminService;

// ===================== GET ALL PENDING LANDLORDS =====================
    @GetMapping("/pending-landlords")
    public ResponseEntity<?> getPendingLandlords() {
        List<landlord_response_dto> result = adminService.getPendingLandlords();
        if (result.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No pending landlord requests found.");
        }
        return ResponseEntity.ok(result);
    }

// ===================== GET ALL APPROVED LANDLORDS =====================
    @GetMapping("/approved-landlords")
    public ResponseEntity<?> getApprovedLandlords() {
        List<landlord_response_dto> result = adminService.getApprovedLandlords();
        if (result.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No approved landlords found.");
        }
        return ResponseEntity.ok(result);
    }

// ===================== GET ALL REJECTED LANDLORDS =====================
    @GetMapping("/rejected-landlords")
    public ResponseEntity<?> getRejectedLandlords() {
        List<landlord_response_dto> result = adminService.getRejectedLandlords();
        if (result.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No rejected landlords found.");
        }
        return ResponseEntity.ok(result);
    }

// ===================== GET SPECIFIC LANDLORD DETAILS =====================
    @GetMapping("/landlord-details")
    public ResponseEntity<?> getLandlordDetails(@RequestParam String username) {
        landlord_response_dto result = adminService.getLandlordDetails(username);
        if (result == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Landlord not found with username: " + username);
        }
        return ResponseEntity.ok(result);
    }

// ===================== APPROVE LANDLORD =====================
    @PutMapping("/approve-landlord")
    public ResponseEntity<String> approveLandlord(@RequestParam String username) {
        String approvedBy = SecurityContextHolder.getContext().getAuthentication().getName();
        String result = adminService.approveLandlord(username, approvedBy);

        if (result.equals("LANDLORD_NOT_FOUND")) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Landlord not found with username: " + username);
        }
        if (result.equals("ALREADY_APPROVED")) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Landlord is already approved.");
        }
        return ResponseEntity.ok("Landlord approved successfully.");
    }

// ===================== REJECT LANDLORD =====================
    @PutMapping("/reject-landlord")
    public ResponseEntity<String> rejectLandlord(@RequestParam String username,
                                                   @RequestBody landlord_reject_dto dto) {
        String rejectedBy = SecurityContextHolder.getContext().getAuthentication().getName();

        if (dto.getRejected_fields() == null || dto.getRejected_fields().isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Please select at least one rejected field.");
        }

        if (dto.getRejected_reason() == null || dto.getRejected_reason().isBlank()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Please provide a rejection reason.");
        }

        String result = adminService.rejectLandlord(username, dto.getRejected_reason(),
                                                     dto.getRejected_fields(), rejectedBy);

        if (result.equals("LANDLORD_NOT_FOUND")) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Landlord not found with username: " + username);
        }
        if (result.equals("ALREADY_REJECTED")) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Landlord is already rejected.");
        }
        return ResponseEntity.ok("Landlord rejected successfully.");
    }
    
 // ===================== GET ALL ESCALATED TENANTS =====================
    @GetMapping("/escalated-tenants")
    public ResponseEntity<?> getEscalatedTenants() {
        List<admin_escalation_dto> result = adminService.getEscalatedTenants();

        if (result.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("No escalated tenant requests found.");
        }
        return ResponseEntity.ok(result);
    }

// ===================== DETACH TENANT =====================
    @PutMapping("/detach-tenant")
    public ResponseEntity<String> detachTenant(@RequestParam String tenantUsername) {
        String adminUsername = SecurityContextHolder.getContext().getAuthentication().getName();
        String result = adminService.detachTenant(tenantUsername, adminUsername);

        return switch (result) {
            case "TENANT_NOT_FOUND" -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                                        .body("Tenant not found.");
            case "NOT_ESCALATED"    -> ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                        .body("This tenant has not escalated their vacate request.");
            default -> ResponseEntity.ok("Tenant successfully detached from landlord.");
        };
    }
}