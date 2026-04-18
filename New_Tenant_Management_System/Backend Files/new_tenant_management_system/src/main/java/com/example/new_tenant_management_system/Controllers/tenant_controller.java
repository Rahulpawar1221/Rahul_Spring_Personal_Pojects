package com.example.new_tenant_management_system.Controllers;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import com.example.new_tenant_management_system.Dto.bill_search_filter_dto;
import com.example.new_tenant_management_system.Dto.tenant_pay_bill_dto;
import com.example.new_tenant_management_system.Dto.tenant_profile_dto;
import com.example.new_tenant_management_system.Dto.tenant_request_dto;
import com.example.new_tenant_management_system.Dto.tenant_tc_submit_response_dto;
import com.example.new_tenant_management_system.Dto.tenant_track_dto;
import com.example.new_tenant_management_system.Dto.tenant_update_profile_dto;
import com.example.new_tenant_management_system.Service.tenant_service;

@RestController
@RequestMapping("/api/tenant")
public class tenant_controller {

    @Autowired
    private tenant_service tenantService;

//====================================== REGISTER TO LANDLORD STARTS HERE =====================================================
    @PostMapping("/register-to-landlord")
    public ResponseEntity<String> registerToLandlord(@RequestBody tenant_request_dto dto) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        String result = tenantService.registerToLandlord(username, dto);

        return switch (result) {
            case "USER_NOT_FOUND"           -> ResponseEntity.status(HttpStatus.NOT_FOUND)  .body("User not found.");
            case "NOT_A_TENANT"             -> ResponseEntity.status(HttpStatus.FORBIDDEN)  .body("Only tenants can use this service.");
            case "INVALID_LANDLORD_CODE"    -> ResponseEntity.status(HttpStatus.NOT_FOUND)  .body("Invalid landlord code. Please check and try again.");
            case "IDENTITY_ALREADY_LINKED"  -> ResponseEntity.status(HttpStatus.CONFLICT)   .body("This Aadhaar/PAN is already linked to another landlord. You cannot register again.");
            case "REQUEST_ALREADY_PENDING"  -> ResponseEntity.status(HttpStatus.CONFLICT)   .body("You already have a pending request. Please wait or cancel it before applying again.");
            case "TERMS_ALREADY_PENDING"    -> ResponseEntity.status(HttpStatus.CONFLICT)   .body("Your previous request is awaiting your response on Terms & Conditions.");
            case "ALREADY_APPROVED"         -> ResponseEntity.status(HttpStatus.CONFLICT)   .body("You are already linked to a landlord.");
            case "MISSING_FULL_NAME"        -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please provide your full name.");
            case "MISSING_PHONE_NUMBER"     -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please provide your phone number.");
            case "MISSING_AADHAR_NUMBER"    -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please provide your Aadhaar number.");
            case "MISSING_PAN_NUMBER"       -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please provide your PAN number.");
            case "MISSING_PERMANENT_ADDRESS"-> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please provide your permanent address.");
            case "MISSING_PERMANENT_CITY"   -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please provide your permanent city.");
            case "MISSING_PERMANENT_STATE"  -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please provide your permanent state.");
            case "MISSING_PERMANENT_PINCODE"-> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please provide your permanent pincode.");
            case "AADHAR_MISMATCH_WITH_PROFILE" ->ResponseEntity.status(HttpStatus.CONFLICT).body("Aadhaar does not match your profile. Please use the same identity.");
            case "PAN_MISMATCH_WITH_PROFILE" ->ResponseEntity.status(HttpStatus.CONFLICT)   .body("PAN does not match your profile. Please use the same identity.");
            case "TENANT_ALREADY_REGISTERED_WITH_LANDLORD" ->ResponseEntity.status(HttpStatus.CONFLICT).body("This tenant (email/username) is already registered with this landlord.");
            default -> ResponseEntity.status(HttpStatus.CREATED).body("Request submitted successfully. You will be notified once the landlord reviews your request.");
        };
    }
    
 // ===================== TRACK REQUEST =====================
    @GetMapping("/track-request")
    public ResponseEntity<?> trackRequest() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        tenant_track_dto result = tenantService.trackRequest(username);

        if (result == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No request found. Please submit a request first.");}
        return ResponseEntity.ok(result);
    }

// ===================== RE-APPLY AFTER FIELDS_REJECTED =====================
    @PutMapping("/re-apply")
    public ResponseEntity<String> reApply(@RequestBody tenant_request_dto dto) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        String result = tenantService.reApply(username, dto);

        if (result.startsWith("REAPPLIED_SUCCESS_")) {
            String remaining = result.split("_")[2];
            return ResponseEntity.ok(
                    "Re-application submitted successfully. Attempts left: " + remaining
            );
        }
        return switch (result) {
            case "TENANT_NOT_FOUND"         -> ResponseEntity.status(HttpStatus.NOT_FOUND)  .body("No tenant profile found.");
            case "NOT_FIELDS_REJECTED"      -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Your request is not in a rejected state.");
            case "NO_REJECTED_FIELDS_FOUND" -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("No rejected fields found. Please contact support.");
            case "MISSING_FULL_NAME"        -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please provide your full name.");
            case "MISSING_PHONE_NUMBER"     -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please provide your phone number.");
            case "MISSING_AADHAR_NUMBER"    -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please provide your Aadhaar number.");
            case "MISSING_PAN_NUMBER"       -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please provide your PAN number.");
            case "MISSING_PERMANENT_ADDRESS"-> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please provide your permanent address.");
            case "MISSING_PERMANENT_CITY"   -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please provide your permanent city.");
            case "MISSING_PERMANENT_STATE"  -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please provide your permanent state.");
            case "MISSING_PERMANENT_PINCODE"-> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please provide your permanent pincode.");
            case "ALREADY_PENDING_REVIEW"   -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Your updated details are already under review by the landlord.");
            case "REAPPLY_LIMIT_EXCEEDED"   -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("You have exceeded the maximum attempts. Please register again.");
            
            default -> ResponseEntity.ok("Re-application submitted successfully. Your request is under review again.");
        };
    }
    
 // ===================== RESPOND TO T&C =====================
    @PutMapping("/respond-to-tc")
    public ResponseEntity<String> respondToTc(@RequestBody tenant_tc_submit_response_dto dto) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        String result = tenantService.respondToTc(username, dto);

        return switch (result) {
            case "TENANT_NOT_FOUND"                -> ResponseEntity.status(HttpStatus.NOT_FOUND)  .body("No tenant profile found.");
            case "NO_TERMS_PENDING"                -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("No Terms & Conditions pending for your response.");
            case "MISSING_RESPONSES"               -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please provide your response for each term.");
            case "INCOMPLETE_RESPONSES"            -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please respond to all terms before submitting.");
            case "NO_TERMS_FOUND"                  -> ResponseEntity.status(HttpStatus.NOT_FOUND)  .body("No terms found. Please contact support.");
            case "IDENTITY_ALREADY_LINKED"         -> ResponseEntity.status(HttpStatus.CONFLICT)   .body("Identity already linked to another landlord. Contact support.");
            case "ALREADY_COMPLETED"               -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Your tenancy process is already completed.");
            case "ALL_ACCEPTED_APPROVED"           -> ResponseEntity.ok("You have accepted all Terms & Conditions. You are now officially linked to your landlord!");
            case "SOME_REJECTED_LANDLORD_NOTIFIED" -> ResponseEntity.ok("Your responses have been submitted. The landlord has been notified about the rejected terms and will resend corrected ones.");
            default                                -> ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Something went wrong.");
        };
    }
    
  //===================== WITHDRAW APPLICATION (unified) =====================
    @PutMapping("/withdraw-application")
    public ResponseEntity<String> withdrawApplication() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        String result = tenantService.withdrawApplication(username);

        return switch (result) {
            case "TENANT_NOT_FOUND" -> ResponseEntity.status(HttpStatus.NOT_FOUND)  .body("No tenant profile found.");
            case "CANNOT_WITHDRAW"  -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("You cannot withdraw at this stage. If you are fully linked to a landlord use the vacate request service instead.");
            default                 -> ResponseEntity.ok("Application withdrawn successfully. Your personal data is intact. You are free to apply to another landlord.");
        };
    }
//======================================== Tenant REGISTER TO LANDLORD ENDS HERE ==============================================
    
//@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@
    
    
//==============================================  Tenant Billing Starts =======================================================
    
    @PostMapping("/search-tenant-bills")
    public ResponseEntity<?> searchBills(@RequestBody bill_search_filter_dto filter) {

        String username = SecurityContextHolder.getContext().getAuthentication().getName();

        try {
            return ResponseEntity.ok(
                    tenantService.searchBillsForTenant(username, filter)
            );
        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest().body(
                    switch (e.getMessage()) {
                        case "INVALID_BILL_STATUS" -> "Invalid bill status provided.";
                        case "INVALID_PAYMENT_STATUS" -> "Invalid payment status provided.";
                        case "INVALID_MONTH_FORMAT" -> "Month must be in format YYYY-MM.";
                        default -> "Invalid filter.";
                    }
            );
        }
    }
    
    
    @GetMapping("/bill-details/{billId}")
    public ResponseEntity<?> getBillDetails(@PathVariable Long billId) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();

        var result = tenantService.getBillDetails(username, billId);
        if (result == null)
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Bill not found.");

        return ResponseEntity.ok(result);
    }
    
    @PostMapping("/pay-bill")
    public ResponseEntity<?> payBill(@RequestBody tenant_pay_bill_dto dto) {

        String username = SecurityContextHolder.getContext().getAuthentication().getName();

        try {
            Map<String, Object> result = tenantService.payBill(username, dto);
            return ResponseEntity.ok(result);

        } catch (IllegalArgumentException ex) {

            return switch (ex.getMessage()) {

                case "TENANT_NOT_FOUND" ->
                        ResponseEntity.status(HttpStatus.NOT_FOUND).body("Tenant not found.");

                case "BILL_NOT_FOUND" ->
                        ResponseEntity.status(HttpStatus.NOT_FOUND).body("Bill not found.");

                case "UNAUTHORIZED" ->
                        ResponseEntity.status(HttpStatus.FORBIDDEN).body("Unauthorized.");

                case "ALREADY_PAID" ->
                        ResponseEntity.badRequest().body("Bill already paid.");

                case "INVALID_BILL_STATE" ->
                        ResponseEntity.badRequest().body("Bill not payable.");

                case "PAYMENT_NOT_INITIALIZED" ->
                        ResponseEntity.badRequest().body("Payment record missing.");

                default ->
                        ResponseEntity.badRequest().body(ex.getMessage());
            };
        }
    }
    
    @GetMapping("/payment-history")
    public ResponseEntity<?> getPaymentHistory() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        return ResponseEntity.ok(tenantService.getPaymentHistory(username));
    }
//==============================================  Tenant Billing Ends  ========================================================
//======================================== POST TENANT ONBOARDING API'S =======================================================
    
    //===================== RAISE VACATE REQUEST =====================
    @PutMapping("/raise-vacate-request")
    public ResponseEntity<String> raiseVacateRequest() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        String result = tenantService.raiseVacateRequest(username);

        return switch (result) {
            case "TENANT_NOT_FOUND"         -> ResponseEntity.status(HttpStatus.NOT_FOUND)  .body("No tenant profile found.");
            case "NOT_APPROVED"             -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("You are not currently linked to any landlord.");
            case "VACATE_ALREADY_REQUESTED" -> ResponseEntity.status(HttpStatus.CONFLICT)   .body("You have already raised a vacate request. Please wait for landlord confirmation.");
            case "PENDING_BILLS_EXIST"      ->ResponseEntity.status(HttpStatus.CONFLICT).body("Please clear all pending bills before raising a vacate request.");
            default                         -> ResponseEntity.ok("Vacate request raised successfully. Your landlord has been notified.");
        };
    }
    
    //===================== ESCALATE TO ADMIN =====================
    @PostMapping("/escalate-to-admin")
    public ResponseEntity<String> escalateToAdmin(@RequestParam String reason) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        String result = tenantService.escalateToAdmin(username, reason);

        if (result.startsWith("TOO_EARLY:")) {
            String daysRemaining = result.substring("TOO_EARLY:".length());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("You cannot escalate yet. Please wait " + daysRemaining
                            + " more day(s) before escalating to admin.");
        }

        return switch (result) {
            case "TENANT_NOT_FOUND"       -> ResponseEntity.status(HttpStatus.NOT_FOUND)  .body("No tenant profile found.");
            case "NOT_IN_VACATE_REQUESTED"-> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("You can only escalate after raising a vacate request that has not been responded to.");
            case "MISSING_REASON"         -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please provide a reason for escalation.");
            default                       -> ResponseEntity.ok("Escalation submitted successfully. Admin has been notified and will review your case.");
        };
    }

    //===================== WITHDRAW VACATE REQUEST =====================
    @PutMapping("/withdraw-vacate-request")
    public ResponseEntity<String> withdrawVacateRequest() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        String result = tenantService.withdrawVacateRequest(username);

        return switch (result) {
            case "TENANT_NOT_FOUND"  -> ResponseEntity.status(HttpStatus.NOT_FOUND)  .body("No tenant profile found.");
            case "NO_VACATE_REQUEST" -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("You have no active vacate request to withdraw.");
            default                  -> ResponseEntity.ok("Vacate request withdrawn successfully. Your tenancy continues as normal.");
        };
    }
    
    //===================== VIEW PROFILE =====================
    @GetMapping("/view-tenant-profile")
    public ResponseEntity<?> getProfile() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        tenant_profile_dto result = tenantService.getProfile(username);

        if (result == null) {return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found.");}
        return ResponseEntity.ok(result);
    }

    //===================== UPDATE PROFILE =====================
    @PutMapping("/update-tenant-profile")
    public ResponseEntity<String> updateProfile(@RequestBody tenant_update_profile_dto dto) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        String result = tenantService.updateProfile(username, dto);

        return switch (result) {
            case "PROFILE_NOT_FOUND" -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Please register under a landlord first before updating your profile.");
            default                  -> ResponseEntity.ok("Profile updated successfully.");
        };
    }
    
//====================================== POST TENANT ONBOARDING API'S END =====================================================

//@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@
    
//==================================  Update Tenant Email All Endpoints  =====================================================
    
    //============  Email Update Request =================
    @PostMapping("/request-email-update")
    public ResponseEntity<String> requestEmailUpdate(@RequestParam String newEmail) {

        String username = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();

        String result = tenantService.requestEmailUpdate(username, newEmail);

        return switch (result) {
            case "TENANT_NOT_FOUND"             -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Tenant not found.");
            case "USER_NOT_FOUND"               -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found.");
            case "EMAIL_ALREADY_EXISTS"         -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Email is already in use.");
            case "OTP_BLOCKED_TRY_AFTER_3_DAYS" -> ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body("You have exceeded OTP attempts. Try again after 3 days.");
            case "OTP_ALREADY_SENT_CHECK_EMAIL" -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("OTP already sent. Please check your email.");
            case "OTP_LIMIT_EXCEEDED_BLOCKED"   -> ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body("Too many OTP requests. You are blocked for 3 days.");
            default                             -> ResponseEntity.ok("OTP sent successfully to your new email.");
        };
    }
    
    
    //===============  Verify Email update Otp  ==============
    @PostMapping("/verify-email-update-otp")
    public ResponseEntity<String> verifyEmailUpdateOtp(@RequestParam String otp) {

        String username = SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getName();

        String result = tenantService.verifyEmailUpdateOtp(username, otp);

        return switch (result) {
            case "TENANT_NOT_FOUND" -> ResponseEntity.status(HttpStatus.NOT_FOUND)  .body("Tenant not found.");
            case "USER_NOT_FOUND"   -> ResponseEntity.status(HttpStatus.NOT_FOUND)  .body("User not found.");
            case "NO_OTP_FOUND"     -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("No OTP request found. Please request OTP first.");
            case "OTP_EXPIRED"      -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("OTP has expired. Please request a new one.");
            case "INVALID_OTP"      -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Invalid OTP entered.");
            default -> ResponseEntity.ok("Email updated successfully.");
        };
    }
// ======================================== Update Tenant Email Ends Here =====================================================
    
//@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@

    
    
}