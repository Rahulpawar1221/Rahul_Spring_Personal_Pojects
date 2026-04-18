package com.example.new_tenant_management_system.Controllers;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.new_tenant_management_system.Dto.admin_response_dto;
import com.example.new_tenant_management_system.Dto.landlord_escalation_dto;
import com.example.new_tenant_management_system.Dto.landlord_reassign_dto;
import com.example.new_tenant_management_system.Dto.admin_dtos.admin_dto;
import com.example.new_tenant_management_system.Service.super_admin_service;
@RestController
@RequestMapping("/api/super-admin")
public class super_admin_controller {
 
    @Autowired
    private super_admin_service superAdminService;
 
// ===================== CREATE ADMIN =====================
    @PostMapping("/create-admin")
    public ResponseEntity<String> createAdmin(@RequestBody admin_dto dto) {
        String result = superAdminService.createAdmin(dto);
 
        if (result.equals("USERNAME_TAKEN")) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("Username already taken, try another username.");
        }
 
        if (result.equals("EMAIL_TAKEN")) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("Email already registered, try another email.");
        }
 
        return ResponseEntity.status(HttpStatus.CREATED).body("Admin created successfully.");
    }
 
// ===================== DEACTIVATE ADMIN =====================
    @PutMapping("/deactivate-admin")
    public ResponseEntity<String> deactivateAdmin(@RequestParam String username) {
        String result = superAdminService.deactivateAdmin(username);
 
        if (result.equals("ADMIN_NOT_FOUND")) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Admin not found with username: " + username);
        }
 
        if (result.equals("ALREADY_DEACTIVATED")) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Admin account is already deactivated.");
        }
 
        return ResponseEntity.ok("Admin account deactivated successfully.");
    }
 
// ===================== ACTIVATE ADMIN =====================
    @PutMapping("/activate-admin")
    public ResponseEntity<String> activateAdmin(@RequestParam String username) {
        String result = superAdminService.activateAdmin(username);
 
        if (result.equals("ADMIN_NOT_FOUND")) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Admin not found with username: " + username);
        }
 
        if (result.equals("ALREADY_ACTIVE")) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Admin account is already active.");
        }
 
        return ResponseEntity.ok("Admin account activated successfully.");
    }
    
 // ===================== GET ALL ESCALATED LANDLORDS =====================
    @GetMapping("/escalated-landlords")
    public ResponseEntity<?> getEscalatedLandlords() {
        List<landlord_escalation_dto> result = superAdminService.getEscalatedLandlords();

        if (result.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("No escalated landlord applications found.");
        }
        return ResponseEntity.ok(result);
    }

// ===================== APPROVE LANDLORD DIRECTLY =====================
    @PutMapping("/approve-landlord-direct")
    public ResponseEntity<String> approveLandlordDirect(@RequestParam String username) {
        String superAdminUsername = SecurityContextHolder.getContext()
                .getAuthentication().getName();
        String result = superAdminService.approveLandlordDirect(username, superAdminUsername);

        return switch (result) {
            case "LANDLORD_NOT_FOUND"      -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                                               .body("Landlord not found.");
            case "NOT_ESCALATED"           -> ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                               .body("This landlord has not escalated their application.");
            case "LANDLORD_APPROVED_DIRECT"-> ResponseEntity.ok("Landlord approved successfully.");
            default -> ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                               .body("Something went wrong.");
        };
    }

// ===================== REASSIGN LANDLORD TO DIFFERENT ADMIN =====================
    @PutMapping("/reassign-landlord")
    public ResponseEntity<String> reassignLandlord(@RequestParam String landlordUsername,
                                                    @RequestBody landlord_reassign_dto dto) {
        String result = superAdminService.reassignLandlord(landlordUsername, dto);

        return switch (result) {
            case "LANDLORD_NOT_FOUND"    -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                                             .body("Landlord not found.");
            case "NOT_ESCALATED"         -> ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                             .body("This landlord has not escalated their application.");
            case "MISSING_ADMIN_USERNAME"-> ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                             .body("Please provide the admin username to reassign to.");
            case "ADMIN_NOT_FOUND"       -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                                             .body("Admin not found with that username.");
            case "ADMIN_INACTIVE"        -> ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                             .body("This admin account is inactive. Please choose an active admin.");
            default -> ResponseEntity.ok("Landlord application reassigned successfully. Admin and landlord have been notified.");
        };
    }
    
 // ===================== GET ALL ADMINS =====================
    @GetMapping("/get-all-admins")
    public ResponseEntity<?> getAllAdmins() {
        List<admin_response_dto> result = superAdminService.getAllAdmins();

        if (result.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("No admins found.");
        }
        return ResponseEntity.ok(result);
    }
}