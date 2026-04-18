package com.example.new_tenant_management_system.Controllers;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.new_tenant_management_system.Dto.tenant_complete_registration_dto;
import com.example.new_tenant_management_system.Dto.tenant_send_otp_dto;
import com.example.new_tenant_management_system.Dto.tenant_verify_otp_dto;
import com.example.new_tenant_management_system.Dto.user_dto;
import com.example.new_tenant_management_system.Service.user_service;

@RestController
@RequestMapping("/api/user")
public class user_controller {

    @Autowired
    private user_service userService;
    
// +++++++++++++++++++++ Register Process Starts Here++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++
// ===================== STEP 1 — SEND OTP =====================
    @PostMapping("/send-otp")
    public ResponseEntity<String> sendOtp(@RequestParam String email) {

    	String result = userService.sendOtp(email);

        return switch (result) {
            case "MISSING_EMAIL" ->ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please provide your email address.");

            case "OTP_SENT"                  ->ResponseEntity.status(HttpStatus.CREATED).body("OTP sent to your email. Please verify within 3 minutes.");
            case "OTP_RESENT"                ->ResponseEntity.status(HttpStatus.OK).body("OTP resent to your email. Please verify within 3 minutes.");
            case "OTP_ALREADY_SENT"          ->ResponseEntity.status(HttpStatus.ACCEPTED).body("An OTP was already sent and is still valid. Please check your email.");
            case "OTP_LIMIT_REACHED"         ->ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body("Maximum OTP resend attempts reached. You are blocked for 15 minutes.");
            case "OTP_BLOCKED_TRY_LATER"     ->ResponseEntity.status(HttpStatus.LOCKED).body("Too many OTP requests. Please try again after 15 minutes.");
            case "USER_ALREADY_REGISTERED"   ->ResponseEntity.status(HttpStatus.CONFLICT).body("This email is already registered. Please login instead.");
            case "COMPLETE_REGISTRATION"     ->ResponseEntity.status(HttpStatus.OK).body("Your email is verified. Please complete registration.");           
            case "ACCOUNT_EXISTS_AS_LANDLORD"->ResponseEntity.status(HttpStatus.CONFLICT).body("This email is already registered as a landlord. Please login as landlord or use a different email.");


            default ->ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body("Something went wrong. Please try again.");
        };
    }

// ===================== STEP 2 — VERIFY OTP =====================
    @PostMapping("/verify-otp")
    public ResponseEntity<String> verifyOtp(
            @RequestParam String email,
            @RequestParam String otp) {

        String result = userService.verifyOtp(email, otp);

        if (result.startsWith("OTP_VERIFIED:")) {
            return ResponseEntity.ok(result);
        }

        return switch (result) {
            case "USER_NOT_FOUND"   -> ResponseEntity.status(HttpStatus.NOT_FOUND)   .body("No account found.");
            case "ALREADY_VERIFIED" -> ResponseEntity.status(HttpStatus.BAD_REQUEST) .body("Email already verified.");
            case "OTP_EXPIRED"      -> ResponseEntity.status(HttpStatus.GONE)        .body("OTP expired.");
            case "INVALID_OTP"      -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid OTP.");
            default -> ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)       .body("Something went wrong.");
        };
    }

// ===================== STEP 3 — COMPLETE REGISTRATION =====================
    @PostMapping("/complete-registration")
    public ResponseEntity<String> completeRegistration(
            @RequestBody tenant_complete_registration_dto dto,
            @RequestHeader("Authorization") String token) {

        token = token.replace("Bearer ", "").replace("bearer ", "").trim();

        String result = userService.completeRegistration(dto, token);

        return switch (result) {
            case "INVALID_TOKEN" ->
                   ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid token");
            case "USER_NOT_FOUND" ->
                   ResponseEntity.status(HttpStatus.NOT_FOUND).body("No account found.");
            case "EMAIL_NOT_VERIFIED" ->
                  ResponseEntity.status(HttpStatus.FORBIDDEN).body("Please verify your email first.");
            case "ALREADY_REGISTERED" ->
                   ResponseEntity.status(HttpStatus.CONFLICT).body("Registration already completed.");
            case "USERNAME_TAKEN" ->
                   ResponseEntity.status(HttpStatus.CONFLICT).body("Username already taken.");
            case "REGISTRATION_COMPLETED" ->
                   ResponseEntity.status(HttpStatus.CREATED).body("Registration completed successfully.");
            case "TOKEN_EXPIRED" ->
                   ResponseEntity.status(HttpStatus.GONE).body("Session expired. Please verify email again.");
            default ->
                   ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Something went wrong.");
        };
    }
// +++++++++++++++++++++++++++++++++++++++++++++++++++Registration Process End Here ++++++++++++++++++++++++++++=
    
    
    
// ===================== LOGIN =====================
    @PostMapping("/login")
    public ResponseEntity<String> login(@RequestBody user_dto dto) {
        String result = userService.login(dto);

        return switch (result) {
            case "USER_NOT_FOUND"            -> ResponseEntity.status(HttpStatus.NOT_FOUND)   .body("User not found.");
            case "REDIRECT_VERIFY_OTP"       -> ResponseEntity.status(HttpStatus.FORBIDDEN)   .body("REDIRECT_VERIFY_OTP");
            case "REDIRECT_SEND_OTP"         -> ResponseEntity.status(HttpStatus.FORBIDDEN)   .body("REDIRECT_SEND_OTP");
            case "REGISTRATION_INCOMPLETE"   -> ResponseEntity.status(HttpStatus.FORBIDDEN)   .body("REGISTRATION_INCOMPLETE");
            case "INVALID_CREDENTIAL"        -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid username or password.");
            case "COMPLETE_LANDLORD_DETAILS" -> ResponseEntity.status(HttpStatus.FORBIDDEN)   .body("COMPLETE_LANDLORD_DETAILS");
            case "LANDLORD_NOT_APPROVED"     -> ResponseEntity.status(HttpStatus.FORBIDDEN)   .body("LANDLORD_NOT_APPROVED");
            default                          -> ResponseEntity.ok(result);
        };
    }
    
// ======================================  Forgot Username/Password Service Start  ============================================
    
//  ===================== FORGOT PASSWORD =====================
    @PostMapping("/forgot-password")
    public ResponseEntity<String> forgotPassword(@RequestParam String usernameOrEmail) {

        String result = userService.forgotPassword(usernameOrEmail);

        if (result.equals("OTP_BLOCKED")) {return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body("Too many attempts. Try again later.");}
        if (result.equals("OTP_LIMIT_EXCEEDED_BLOCKED")) {return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body("Too many OTP requests. You are blocked for 24 hours.");}
        if (result.equals("OTP_ALREADY_SENT")) {return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body("OTP already sent. Please check your email.");}
        // 🔒 generic response (security)
        return ResponseEntity.ok("If account exists, OTP has been sent.");
    }

//  ===================== VERIFY FORGOT PASSWORD OTP =====================
    @PostMapping("/verify-forgot-password-otp")
    public ResponseEntity<?> verifyForgotPasswordOtp(
            @RequestParam String usernameOrEmail,
            @RequestParam String otp) {

        String token = userService.verifyForgotPasswordOtp(usernameOrEmail, otp);

        if (token.equals("INVALID_OR_EXPIRED")) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Invalid or expired OTP");
        }

        // ✅ RETURN TOKEN CLEANLY (JSON)
        return ResponseEntity.ok(Map.of(
                "resetToken", token
        ));
    }

//  ===================== RESET PASSWORD =====================
    @PutMapping("/reset-password")
    public ResponseEntity<String> resetPassword(@RequestBody Map<String, String> body) {

        String resetToken = body.get("resetToken");
        String newPassword = body.get("newPassword");

        // 🔴 NULL SAFETY (NEW)
        if (resetToken == null || newPassword == null) {
            return ResponseEntity.badRequest().body("Missing required fields");
        }

        String result = userService.resetPassword(resetToken, newPassword);

        if (result.equals("INVALID_TOKEN"))
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Invalid or expired token");

        if (result.equals("USER_NOT_FOUND"))
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("User not found");

        if (result.equals("SAME_AS_OLD_PASSWORD"))
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("New password cannot be same as old password");

        if (result.equals("WEAK_PASSWORD"))
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Password must be at least 8 characters");

        return ResponseEntity.ok("Password reset successful");
    }
//  ===================== FORGOT USERNAME =====================
    @PostMapping("/forgot-username")
    public ResponseEntity<String> forgotUsername(@RequestParam String email) {
        userService.forgotUsername(email);
        // 🔒 SAME RESPONSE ALWAYS
        return ResponseEntity.ok("If account exists, username has been sent to your email.");
    }
//=====================================  Forgot Username/Password Services End  ========================================
}