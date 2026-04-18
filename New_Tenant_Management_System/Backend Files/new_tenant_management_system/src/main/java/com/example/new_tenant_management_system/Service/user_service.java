package com.example.new_tenant_management_system.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import com.example.new_tenant_management_system.Configuration.jwt_util;
import com.example.new_tenant_management_system.Dto.tenant_complete_registration_dto;
import com.example.new_tenant_management_system.Dto.tenant_send_otp_dto;
import com.example.new_tenant_management_system.Dto.tenant_verify_otp_dto;
import com.example.new_tenant_management_system.Dto.user_dto;
import com.example.new_tenant_management_system.Entity.LandlordApprovalStatus;
import com.example.new_tenant_management_system.Entity.Roles;
import com.example.new_tenant_management_system.Entity.admin_entity;
import com.example.new_tenant_management_system.Entity.landlord_entity;
import com.example.new_tenant_management_system.Entity.super_admin_entity;
import com.example.new_tenant_management_system.Entity.user_entity;
import com.example.new_tenant_management_system.Repository.admin_repository;
import com.example.new_tenant_management_system.Repository.landlord_repository;
import com.example.new_tenant_management_system.Repository.super_admin_repository;
import com.example.new_tenant_management_system.Repository.user_repository;
import java.time.temporal.ChronoUnit;

@Service
public class user_service {

    @Autowired private user_repository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private jwt_util jwtUtil;
    @Autowired private JavaMailSender mailSender;
    @Autowired private super_admin_repository superAdminRepository;
    @Autowired private admin_repository adminRepository;
    @Autowired private landlord_repository landlordRepository;

// ===================== SCHEDULERS =====================

    // Runs every hour — deletes unverified users older than 1 day
    @Scheduled(fixedRate = 3600000)
    @Transactional
    public void deleteUnverifiedUsers() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(1);
        userRepository.deleteUnverifiedUsers(cutoff);
    }

    @Scheduled(fixedRate = 60000) // every minute
    @Transactional
    public void clearExpiredRegistrationOtps() {
        userRepository.clearExpiredRegistrationOtps(LocalDateTime.now());
    }
    
    // Runs every hour — deletes verified but incomplete registrations older than 3 days
    @Scheduled(fixedRate = 3600000)
    @Transactional
    public void deleteIncompleteRegistrations() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(3);
        userRepository.deleteIncompleteRegistrations(cutoff);
    }

    // Runs every minute — clears expired forgot password OTPs for verified users
    @Scheduled(fixedRate = 60000)
    @Transactional
    public void clearExpiredForgotPasswordOtps() {
        userRepository.clearExpiredForgotPasswordOtps(LocalDateTime.now());
    }

    // Runs every hour — deletes unverified landlords after 15 mins
    @Scheduled(fixedRate = 3600000)
    @Transactional
    public void deleteExpiredUnverifiedLandlords() {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(15);
        landlordRepository.deleteExpiredUnverifiedLandlords(cutoff);
    }

    // Runs every hour — deletes rejected landlords after 3 days
    @Scheduled(fixedRate = 3600000)
    @Transactional
    public void deleteExpiredRejectedLandlords() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(3);
        landlordRepository.deleteExpiredRejectedLandlords(cutoff);
    }

    // Runs every hour — deletes abandoned landlord Screen 3 after 7 days
    @Scheduled(fixedRate = 3600000)
    @Transactional
    public void deleteAbandonedLandlordRegistrations() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(7);
        List<landlord_entity> abandonedLandlords = landlordRepository
                .findAbandonedRegistrations(cutoff);
        for (landlord_entity landlord : abandonedLandlords) {
            user_entity user = userRepository.findByUsername(landlord.getUsername()).orElse(null);
            if (user != null) userRepository.delete(user);
            landlordRepository.delete(landlord);
        }
    }
    
    @Scheduled(fixedRate = 3600000)
    @Transactional
    public void clearUsedRegistrationTokens() {
        userRepository.clearUsedRegistrationTokens();
    }
// ======================================== Register Process Starts Here ======================================================
// ===================== STEP 1 — SEND OTP =====================
    @Transactional
    public String sendOtp(String email) {

        if (email == null || email.isBlank())
            return "MISSING_EMAIL";

        email = email.trim().toLowerCase();
        user_entity user = userRepository.findByEmail(email).orElse(null);

        if (user != null && user.getRole() == Roles.LANDLORD) {
            return "ACCOUNT_EXISTS_AS_LANDLORD";
        }
        
        if (user == null) {
            String plainOtp = generateOtp();

            user_entity newUser = new user_entity();
            newUser.setEmail(email);
            newUser.setRole(Roles.TENANT);
            newUser.setEmail_verified(false);
            newUser.setRegistration_completed(false);
            newUser.setVerified(false);
            newUser.setOtp(passwordEncoder.encode(plainOtp));
            newUser.setOtp_expiry(LocalDateTime.now().plusMinutes(3));
            newUser.setOtp_resend_count(1);
            newUser.setCreated_at(LocalDateTime.now());

            userRepository.save(newUser);
            sendOtpEmail(email, plainOtp);
            return "OTP_SENT";
        }

        if (user.isEmail_verified() && user.isRegistration_completed())
            return "USER_ALREADY_REGISTERED";

        if (user.isEmail_verified() && !user.isRegistration_completed())
            return "COMPLETE_REGISTRATION";

        if (user.getOtp_block_until() != null &&
            LocalDateTime.now().isAfter(user.getOtp_block_until())) {
            user.setOtp_resend_count(0);
            user.setOtp_block_until(null);
        }

        if (user.getOtp_block_until() != null &&
            LocalDateTime.now().isBefore(user.getOtp_block_until()))
            return "OTP_BLOCKED_TRY_LATER";

        if (user.getOtp_resend_count() >= 3) {
            user.setOtp_block_until(LocalDateTime.now().plusMinutes(15));
            userRepository.save(user);
            return "OTP_LIMIT_REACHED";
        }

        if (user.getOtp_expiry() != null &&
            LocalDateTime.now().isBefore(user.getOtp_expiry()))
            return "OTP_ALREADY_SENT";

        String plainOtp = generateOtp();
        user.setOtp(passwordEncoder.encode(plainOtp));
        user.setOtp_expiry(LocalDateTime.now().plusMinutes(3));
        user.setOtp_resend_count(user.getOtp_resend_count() + 1);

        userRepository.save(user);
        sendOtpEmail(email, plainOtp);

        return "OTP_RESENT";
    }

 // ===================== STEP 2 — VERIFY OTP =====================
    @Transactional
    public String verifyOtp(String email, String otp) {

        email = email.trim().toLowerCase();
        user_entity user = userRepository.findByEmail(email).orElse(null);

        if (user == null) return "USER_NOT_FOUND";

        if (user.isEmail_verified()) return "ALREADY_VERIFIED";

        if (user.getOtp_expiry() == null ||
            LocalDateTime.now().isAfter(user.getOtp_expiry()))
            return "OTP_EXPIRED";

        if (!passwordEncoder.matches(otp, user.getOtp()))
            return "INVALID_OTP";

        user.setEmail_verified(true);
        user.setVerified(true);
        user.setOtp(null);
        user.setOtp_expiry(null);

        String token = jwtUtil.generateRegistrationToken(user.getEmail());
        user.setRegistration_token(token);
        user.setRegistration_token_expiry(LocalDateTime.now().plusMinutes(15));

        userRepository.save(user);

        return "OTP_VERIFIED:" + token;
    }

// ===================== STEP 3 — COMPLETE REGISTRATION =====================
    @Transactional
    public String completeRegistration(tenant_complete_registration_dto dto, String token) {

        String email = jwtUtil.extractUsername(token);
        email = email == null ? null : email.trim().toLowerCase();

        if (!jwtUtil.validateRegistrationToken(token, email))
            return "INVALID_TOKEN";

        user_entity user = userRepository.findByEmail(email).orElse(null);
        if (dto.getUsername() == null || dto.getUsername().trim().length() < 6) {
            return "INVALID_USERNAME";
        }
        if (!dto.getPassword().matches("^(?=.*[A-Z])(?=.*\\d)(?=.*[!@#$%^&*()]).{6,}$")) {
            return "INVALID_PASSWORD";
        }
        if (user == null) return "USER_NOT_FOUND";
        if (!user.isEmail_verified()) return "EMAIL_NOT_VERIFIED";
        if (user.isRegistration_completed()) return "ALREADY_REGISTERED";
        if (user.getRegistration_token_expiry() == null ||
            LocalDateTime.now().isAfter(user.getRegistration_token_expiry()))
            return "TOKEN_EXPIRED";
        if (userRepository.existsByUsername(dto.getUsername().trim()))
            return "USERNAME_TAKEN";

        user.setUsername(dto.getUsername().trim());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRegistration_completed(true);
        user.setVerified(true);

        user.setRegistration_token(null);
        user.setRegistration_token_expiry(null);

        user.setOtp(null);
        user.setOtp_expiry(null);
        user.setOtp_resend_count(0);

        userRepository.save(user);

        return "REGISTRATION_COMPLETED";
    }
// ================================================= Register Process end Here ================================================
// ===================== LOGIN =====================
    @Transactional
    public String login(user_dto dto) {

    	String input = dto.getUsername().trim().toLowerCase();
    	user_entity existingUser = userRepository.findByUsername(input).orElse(null);
    	if (existingUser == null) {
    	    existingUser = userRepository.findByEmail(input).orElse(null);
    	}

        if (existingUser == null)
            return "USER_NOT_FOUND";

        // EMAIL NOT VERIFIED CASE
        if (!existingUser.isEmail_verified()) {

            if (existingUser.getOtp_expiry() != null &&
                LocalDateTime.now().isBefore(existingUser.getOtp_expiry())) {
                return "REDIRECT_VERIFY_OTP";
            } else {
                return "REDIRECT_SEND_OTP";
            }
        }
        
        if (!existingUser.isRegistration_completed())
            return "REGISTRATION_INCOMPLETE";
        
        if (!passwordEncoder.matches(dto.getPassword(), existingUser.getPassword()))
            return "INVALID_CREDENTIAL";
        
        if (existingUser.getRole() == Roles.LANDLORD) {
            landlord_entity landlord = landlordRepository.findByUser(existingUser).orElse(null);

            if (landlord == null)
                return "COMPLETE_LANDLORD_DETAILS";

            if (landlord.getApproval_status() != LandlordApprovalStatus.APPROVED)
                return "LANDLORD_NOT_APPROVED";
        } 

        String token = "Token:- " + jwtUtil.generateToken(
                existingUser.getUsername(), existingUser.getRole().name());
        return token;
    }

// ===================================== Forgot Username/Password Service Start ===============================================
// ===================== FORGOT PASSWORD =====================
    @Transactional
    public String forgotPassword(String usernameOrEmail) {

        usernameOrEmail = usernameOrEmail.trim().toLowerCase();

        user_entity user = userRepository.findByUsername(usernameOrEmail).orElse(null);
        if (user == null) user = userRepository.findByEmail(usernameOrEmail).orElse(null);

        if (user == null) return "IF_EXISTS";

        LocalDateTime now = LocalDateTime.now();

        // 🔴 BLOCK CHECK
        if (user.getOtp_block_until() != null &&
            user.getOtp_block_until().isAfter(now)) {
            return "OTP_BLOCKED";
        }

        // ✅ RESET BLOCK IF EXPIRED
        if (user.getOtp_block_until() != null &&
            user.getOtp_block_until().isBefore(now)) {
            user.setOtp_block_until(null);
            user.setOtp_resend_count(0);
        }

        // 🔴 COOLDOWN (NEW)
        if (user.getOtp_expiry() != null && now.isBefore(user.getOtp_expiry())) {
            return "OTP_ALREADY_SENT";
        }

        Integer count = user.getOtp_resend_count();
        if (count == null) count = 0;

        // 🔴 LIMIT HIT
        if (count >= 3) {
            user.setOtp_block_until(now.plusHours(24));
            user.setOtp_resend_count(0);
            userRepository.save(user);
            return "OTP_LIMIT_EXCEEDED_BLOCKED";
        }

        // 🔥 GENERATE OTP
        String otp = generateOtp();

        user.setOtp(passwordEncoder.encode(otp));
        user.setOtp_expiry(now.plusMinutes(5));
        user.setOtp_resend_count(count + 1);
        user.setOtp_attempt_count(0); // 🔥 reset attempts on new OTP

        userRepository.save(user);

        sendForgotPasswordOtpEmail(user.getEmail(), otp);

        return "OTP_SENT";
    }

// ===================== VERIFY FORGOT PASSWORD OTP =====================
    @Transactional
    public String verifyForgotPasswordOtp(String usernameOrEmail, String submittedOtp) {

        usernameOrEmail = usernameOrEmail.trim().toLowerCase();

        user_entity user = userRepository.findByUsername(usernameOrEmail).orElse(null);
        if (user == null) user = userRepository.findByEmail(usernameOrEmail).orElse(null);
        if (user == null) return "INVALID_OR_EXPIRED";

        if (user.getOtp_expiry() == null ||
            LocalDateTime.now().isAfter(user.getOtp_expiry())) {

            user.setOtp(null);
            user.setOtp_expiry(null);
            user.setOtp_attempt_count(0);
            userRepository.save(user);

            return "INVALID_OR_EXPIRED";
        }

        // 🔴 ATTEMPT LIMIT
        if (!passwordEncoder.matches(submittedOtp, user.getOtp())) {

            int attempts = user.getOtp_attempt_count() == null ? 0 : user.getOtp_attempt_count();

            if (attempts >= 5) {
                user.setOtp(null);
                user.setOtp_expiry(null);
                user.setOtp_attempt_count(0);
                userRepository.save(user);
                return "INVALID_OR_EXPIRED";
            }

            user.setOtp_attempt_count(attempts + 1);
            userRepository.save(user);

            return "INVALID_OR_EXPIRED";
        }

        // ✅ SUCCESS → CLEAR OTP + RESET FLAGS
        user.setOtp(null);
        user.setOtp_expiry(null);
        user.setOtp_attempt_count(0);
        user.setOtp_resend_count(0);

        // 🔥 NEW: RESET TOKEN USAGE FLAG
        user.setPassword_reset_used(false);

        userRepository.save(user);

        String resetToken = jwtUtil.generatePasswordResetToken(user.getUsername());

        return resetToken;
    }

// ===================== RESET PASSWORD =====================
    @Transactional
    public String resetPassword(String resetToken, String newPassword) {

        if (resetToken == null || resetToken.isBlank())
            return "INVALID_TOKEN";

        if (!jwtUtil.validatePasswordResetToken(resetToken))
            return "INVALID_TOKEN";

        if (newPassword == null)
            return "WEAK_PASSWORD";

        newPassword = newPassword.trim();

        String username = jwtUtil.extractUsername(resetToken);

        user_entity user = userRepository.findByUsername(username).orElse(null);
        if (user == null) return "USER_NOT_FOUND";

        // 🔴 NEW: ONE-TIME TOKEN CHECK
        if (Boolean.TRUE.equals(user.getPassword_reset_used())) {
            return "INVALID_TOKEN";
        }

        if (newPassword.length() < 8)
            return "WEAK_PASSWORD";

        // 🔴 SAME PASSWORD CHECK
        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            return "SAME_AS_OLD_PASSWORD";
        }

        user.setPassword(passwordEncoder.encode(newPassword));

        // 🔥 MARK TOKEN AS USED
        user.setPassword_reset_used(true);

        userRepository.save(user);

        return "SUCCESS";
    }

// ===================== FORGOT USERNAME =====================
    public String forgotUsername(String email) {

        email = email.trim().toLowerCase();
        user_entity user = userRepository.findByEmail(email).orElse(null);
        // 🔒 always same response (prevent enumeration)
        if (user == null) {
            return "IF_EXISTS_SENT";
        }
        // 🔒 mask for logs / UI
        String masked = maskUsername(user.getUsername());
        // ✅ send FULL username in email (controlled environment)
        sendForgotUsernameEmail(user.getEmail(), user.getUsername());
        return "IF_EXISTS_SENT";
    }
//======================================= Forgot Username/Password Servcie End ================================================
    
    
//======================================= Other Helper Methods ================================================================
    
//  ===================== Mask Username ====================
    
    private String maskUsername(String username) {
        if (username.length() <= 3) return "***";
        return username.substring(0, 2) + "***" + username.substring(username.length() - 1);
    }

//======================================= EMAIL HELPERS =======================================================================
    private void sendOtpEmail(String toEmail, String otp) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(toEmail);
        message.setSubject("TMS - Email Verification OTP");
        message.setText("Dear User,\n\nYour OTP for email verification is: " + otp
                + "\n\nThis OTP is valid for 3 minutes only."
                + "\n\nDo not share this OTP with anyone."
                + "\n\nRegards,\nTMS Team");
        mailSender.send(message);
    }

    private void sendForgotPasswordOtpEmail(String toEmail, String otp) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(toEmail);
        message.setSubject("TMS - Forgot Password OTP");
        message.setText("Dear User,\n\nYour OTP for password reset is: " + otp
                + "\n\nThis OTP is valid for 5 minutes only."
                + "\n\nDo not share this OTP with anyone."
                + "\n\nRegards,\nTMS Team");
        mailSender.send(message);
    }

    private void sendForgotUsernameEmail(String toEmail, String username) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(toEmail);
        message.setSubject("TMS - Forgot Username");
        message.setText("Dear User,\n\nYour Username linked to this account is: " + username
                + "\n\nIf you did not request this please ignore!"
                + "\n\nRegards,\nTMS Team");
        mailSender.send(message);
    }

    private String generateOtp() {
        Random random = new Random();
        int otp = 100000 + random.nextInt(900000);
        return String.valueOf(otp);
    }
}