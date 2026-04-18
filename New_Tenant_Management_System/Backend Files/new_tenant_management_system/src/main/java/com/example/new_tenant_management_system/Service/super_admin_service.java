package com.example.new_tenant_management_system.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.new_tenant_management_system.Dto.admin_response_dto;
import com.example.new_tenant_management_system.Dto.landlord_escalation_dto;
import com.example.new_tenant_management_system.Dto.landlord_reassign_dto;
import com.example.new_tenant_management_system.Dto.admin_dtos.admin_dto;
import com.example.new_tenant_management_system.Entity.admin_entity;
import com.example.new_tenant_management_system.Entity.landlord_entity;
import com.example.new_tenant_management_system.Entity.LandlordApprovalStatus;
import com.example.new_tenant_management_system.Entity.Roles;
import com.example.new_tenant_management_system.Entity.user_entity;
import com.example.new_tenant_management_system.Repository.admin_repository;
import com.example.new_tenant_management_system.Repository.landlord_repository;
import com.example.new_tenant_management_system.Repository.user_repository;
 
@Service
public class super_admin_service {
 
    @Autowired
    private admin_repository adminRepository;
 
    @Autowired
    private user_repository userRepository;
 
    @Autowired
    private PasswordEncoder passwordEncoder;
    
    @Autowired
    private landlord_repository landlordRepository;

    @Autowired
    private JavaMailSender mailSender;
 
// ===================== CREATE ADMIN =====================
    @Transactional
    public String createAdmin(admin_dto dto) {
 
        String loggedInSuperAdmin = SecurityContextHolder.getContext().getAuthentication().getName();
 
        if (adminRepository.existsByUsername(dto.getUsername())) {
            return "USERNAME_TAKEN";
        }
 
        if (adminRepository.existsByEmail(dto.getEmail())) {
            return "EMAIL_TAKEN";
        }
 
        if (userRepository.existsByUsername(dto.getUsername())) {
            return "USERNAME_TAKEN";
        }
 
        if (userRepository.existsByEmail(dto.getEmail())) {
            return "EMAIL_TAKEN";
        }
 
        String encodedPassword = passwordEncoder.encode(dto.getPassword());
 
        // Save to admin_entity
        admin_entity newAdmin = new admin_entity();
        newAdmin.setUsername(dto.getUsername());
        newAdmin.setEmail(dto.getEmail());
        newAdmin.setPassword(encodedPassword);
        newAdmin.setRole(Roles.ADMIN);
        newAdmin.setActive(true);
        newAdmin.setCreated_at(LocalDateTime.now());
        newAdmin.setCreated_by(loggedInSuperAdmin);
        adminRepository.save(newAdmin);
 
        // Save to user_entity for login access
        user_entity newUser = new user_entity();
        newUser.setUsername(dto.getUsername());
        newUser.setEmail(dto.getEmail());
        newUser.setPassword(encodedPassword);
        newUser.setRole(Roles.ADMIN);
        newUser.setVerified(true);
        userRepository.save(newUser);
 
        return "ADMIN_CREATED";
    }
 
// ===================== DEACTIVATE ADMIN =====================
    @Transactional
    public String deactivateAdmin(String username) {
 
        admin_entity admin = adminRepository.findByUsername(username).orElse(null);
 
        if (admin == null) {
            return "ADMIN_NOT_FOUND";
        }
 
        if (!admin.isActive()) {
            return "ALREADY_DEACTIVATED";
        }
 
        admin.setActive(false);
        adminRepository.save(admin);
 
        return "ADMIN_DEACTIVATED";
    }
 
// ===================== ACTIVATE ADMIN =====================
    @Transactional
    public String activateAdmin(String username) {
 
        admin_entity admin = adminRepository.findByUsername(username).orElse(null);
 
        if (admin == null) {
            return "ADMIN_NOT_FOUND";
        }
 
        if (admin.isActive()) {
            return "ALREADY_ACTIVE";
        }
 
        admin.setActive(true);
        adminRepository.save(admin);
 
        return "ADMIN_ACTIVATED";
    }
    
 // ===================== GET ALL ESCALATED LANDLORDS =====================
    public List<landlord_escalation_dto> getEscalatedLandlords() {

        List<landlord_entity> escalatedLandlords = landlordRepository
                .findAllEscalatedLandlords(LandlordApprovalStatus.ESCALATED);

        return escalatedLandlords.stream()
                .map(landlord_escalation_dto::new)
                .collect(Collectors.toList());
    }

// ===================== APPROVE LANDLORD DIRECTLY =====================
    @Transactional
    public String approveLandlordDirect(String username, String approvedBy) {

        landlord_entity landlord = landlordRepository.findByUsername(username).orElse(null);
        if (landlord == null) return "LANDLORD_NOT_FOUND";
        if (landlord.getApproval_status() != LandlordApprovalStatus.ESCALATED)
            return "NOT_ESCALATED";

        String landlordCode = "LLC-" + UUID.randomUUID().toString()
                .substring(0, 8).toUpperCase();

        landlord.setApproval_status(LandlordApprovalStatus.APPROVED);
        landlord.setApproved_by(approvedBy);
        landlord.setApproved_at(LocalDateTime.now());
        landlord.setLandlord_code(landlordCode);
        landlord.setEscalation_reason(null);
        landlord.setEscalated_at(null);
        landlordRepository.save(landlord);

        // Update user_entity role
        user_entity user = userRepository.findByUsername(username).orElse(null);
        if (user != null) {
            user.setRole(Roles.LANDLORD);
            userRepository.save(user);
        }

        sendDirectApprovalEmail(landlord.getEmail(), landlord.getUsername(), landlordCode);

        return "LANDLORD_APPROVED_DIRECT";
    }

// ===================== REASSIGN LANDLORD TO DIFFERENT ADMIN =====================
    @Transactional
    public String reassignLandlord(String landlordUsername, landlord_reassign_dto dto) {

        landlord_entity landlord = landlordRepository.findByUsername(landlordUsername).orElse(null);
        if (landlord == null) return "LANDLORD_NOT_FOUND";
        if (landlord.getApproval_status() != LandlordApprovalStatus.ESCALATED)
            return "NOT_ESCALATED";

        if (dto.getAdmin_username() == null || dto.getAdmin_username().isBlank())
            return "MISSING_ADMIN_USERNAME";

        // Verify admin exists
        admin_entity admin = adminRepository.findByUsername(dto.getAdmin_username()).orElse(null);
        if (admin == null) return "ADMIN_NOT_FOUND";
        if (!admin.isActive()) return "ADMIN_INACTIVE";

        // Reset to PENDING and assign to new admin
        landlord.setApproval_status(LandlordApprovalStatus.PENDING);
        landlord.setApproved_by(dto.getAdmin_username());
        landlord.setEscalation_reason(null);
        landlord.setEscalated_at(null);
        landlordRepository.save(landlord);

        // Notify new admin
        sendReassignmentEmailToAdmin(admin.getEmail(), admin.getUsername(),
                landlord.getUsername(), landlord.getFull_name());

        // Notify landlord
        sendReassignmentNotificationToLandlord(landlord.getEmail(),
                landlord.getUsername(), landlord.getFull_name());

        return "LANDLORD_REASSIGNED";
    }
    
 // ===================== GET ALL ADMINS =====================
    public List<admin_response_dto> getAllAdmins() {
        List<admin_entity> admins = adminRepository.findAll();
        return admins.stream()
                .map(admin_response_dto::new)
                .collect(Collectors.toList());
    }
    
//============================================= EMAIL HELPERS ==============================================================
    private void sendDirectApprovalEmail(String toEmail, String username, String landlordCode) {
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setTo(toEmail);
        msg.setSubject("TMS - Landlord Application Approved!");
        msg.setText("Dear " + username + ",\n\nCongratulations! Your landlord application"
                + " has been approved by the Super Admin."
                + "\n\nYour Landlord Code is: " + landlordCode
                + "\n\nYou can now login to the TMS platform."
                + "\n\nRegards,\nTMS Team");
        mailSender.send(msg);
    }

    private void sendReassignmentEmailToAdmin(String toEmail, String adminUsername,
                                               String landlordUsername, String landlordFullName) {
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setTo(toEmail);
        msg.setSubject("TMS - Landlord Application Assigned to You");
        msg.setText("Dear " + adminUsername + ",\n\nLandlord application of " + landlordFullName
                + " (username: " + landlordUsername + ") has been reassigned to you"
                + " by the Super Admin for review."
                + "\n\nPlease login to your dashboard to review and take action."
                + "\n\nRegards,\nTMS Team");
        mailSender.send(msg);
    }

    private void sendReassignmentNotificationToLandlord(String toEmail, String username,
                                                         String fullName) {
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setTo(toEmail);
        msg.setSubject("TMS - Application Under Review");
        msg.setText("Dear " + fullName + ",\n\nYour landlord application has been"
                + " reassigned to a new admin for review by the Super Admin."
                + "\n\nYou will be notified once a decision has been made."
                + "\n\nRegards,\nTMS Team");
        mailSender.send(msg);
    }
}
