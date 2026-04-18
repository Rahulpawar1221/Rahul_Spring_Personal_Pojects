package com.example.new_tenant_management_system.Controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.new_tenant_management_system.Dto.activate_tenant_billing_dto;
import com.example.new_tenant_management_system.Dto.bill_search_filter_dto;
import com.example.new_tenant_management_system.Dto.landlord_details_dto;
import com.example.new_tenant_management_system.Dto.landlord_register_dto;
import com.example.new_tenant_management_system.Dto.landlord_resend_tc_dto;
import com.example.new_tenant_management_system.Dto.landlord_send_proposal_dto;
import com.example.new_tenant_management_system.Dto.landlord_track_application_dto;
import com.example.new_tenant_management_system.Service.landlord_service;

import java.security.Principal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import com.example.new_tenant_management_system.Dto.landlord_send_tc_dto;
import com.example.new_tenant_management_system.Dto.landlord_tenant_update_dto;
import com.example.new_tenant_management_system.Dto.tenant_field_review_dto;
import com.example.new_tenant_management_system.Dto.tenant_response_dto;
import com.example.new_tenant_management_system.Dto.tenant_tc_status_dto;
import com.example.new_tenant_management_system.Dto.tenants_without_bills_response_dto;
import com.example.new_tenant_management_system.Entity.tenant_entity;

@RestController
@RequestMapping("/api/landlord")
public class landlord_controller {

	@Autowired
	private landlord_service landlordService;

//============================== Landlord Registration Starts Here =========================================
	// ===================== SEND OTP =====================
	@PostMapping("/send-otp")
	public ResponseEntity<String> sendOtp(@RequestParam String email) {

		String result = landlordService.sendOtp(email);

		return switch (result) {
		case "MISSING_EMAIL" -> ResponseEntity.badRequest().body("Email required");
		case "OTP_SENT" -> ResponseEntity.status(201).body("If account exists, OTP has been sent");
		case "OTP_RESENT" -> ResponseEntity.ok("OTP resent");
		case "OTP_ALREADY_SENT" -> ResponseEntity.status(202).body("OTP already sent");
		case "OTP_LIMIT_REACHED" -> ResponseEntity.status(429).body("Limit reached");
		case "USER_ALREADY_REGISTERED" -> ResponseEntity.status(409).body("Email Already registered");
		case "ACCOUNT_EXISTS_AS_TENANT" -> ResponseEntity.status(409).body("This email is already registered as a tenant. Please login as tenant or use a different email.");

		default -> ResponseEntity.internalServerError().body("Error");
		};
	}

	// ===================== VERIFY OTP =====================
	@PostMapping("/verify-otp")
	public ResponseEntity<String> verifyOtp(@RequestParam String email, @RequestParam String otp) {

		String result = landlordService.verifyOtp(email, otp);

		if (result.startsWith("OTP_VERIFIED:")) {
			return ResponseEntity.ok(result);
		}

		return switch (result) {
		case "USER_NOT_FOUND" -> ResponseEntity.status(404).body("User not found");
		case "ALREADY_VERIFIED" -> ResponseEntity.badRequest().body("Already verified");
		case "OTP_EXPIRED" -> ResponseEntity.status(410).body("OTP expired");
		case "INVALID_OTP" -> ResponseEntity.status(401).body("Invalid OTP");
		default -> ResponseEntity.internalServerError().body("Error");
		};
	}

	// ===================== COMPLETE REGISTRATION =====================
	@PostMapping("/complete-registration")
	public ResponseEntity<String> completeRegistration(@RequestBody landlord_register_dto dto,
			@RequestHeader("Authorization") String token) {

		token = token.replace("Bearer ", "").replace("bearer ", "").trim();

		String result = landlordService.completeRegistration(dto, token);

		if (result.startsWith("SUBMIT_DETAILS_TOKEN:")) {
			return ResponseEntity.ok(result);
		}

		return switch (result) {
		case "INVALID_TOKEN" -> ResponseEntity.status(401).body("Invalid token");
		case "USER_NOT_FOUND" -> ResponseEntity.status(404).body("User not found");
		case "USERNAME_TAKEN" -> ResponseEntity.status(409).body("Username taken");
		default -> ResponseEntity.internalServerError().body("Error");
		};
	}

	// ===================== SUBMIT DETAILS =====================
	@PostMapping("/submit-details")
	public ResponseEntity<String> submitDetails(@RequestBody landlord_details_dto dto,
			@RequestHeader("Authorization") String token) {

		token = token.replace("Bearer ", "");

		String result = landlordService.submitDetails(dto, token);

		return switch (result) {
		case "INVALID_TOKEN" -> ResponseEntity.status(401).body("Invalid token");
		case "USER_NOT_FOUND" -> ResponseEntity.status(404).body("User not found");
		case "REGISTRATION_INCOMPLETE" -> ResponseEntity.status(403).body("Complete registration first");
		case "DETAILS_ALREADY_SUBMITTED" -> ResponseEntity.status(409).body("Application already submitted");
		case "LANDLORD_REGISTERED_SUCCESSFULLY" -> ResponseEntity.status(201)
				.body("Your Application has been send for verification.You can Track your application.");
		default -> ResponseEntity.internalServerError().body("Error");
		};
	}

	// ===================== TRACK APPLICATION - Public =====================
	@GetMapping("/track-application")
	public ResponseEntity<?> trackApplication(@RequestParam String usernameOrEmail) {
		landlord_track_application_dto result = landlordService.trackApplication(usernameOrEmail);

		if (result == null) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND)
					.body("No application found with this username or email.");
		}
		return ResponseEntity.ok(result);
	}

	// ===================== RE-APPLY AFTER REJECTION =====================
	@PutMapping("/re-apply")
	public ResponseEntity<String> reApply(@RequestParam String username, @RequestBody landlord_details_dto dto) {
		String result = landlordService.reApply(username, dto);

		if (result.equals("LANDLORD_NOT_FOUND")) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Landlord not found.");
		}
		if (result.equals("NOT_REJECTED")) {
			return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Your application is not in rejected state.");
		}
		if (result.equals("NO_REJECTED_FIELDS_FOUND")) {
			return ResponseEntity.status(HttpStatus.BAD_REQUEST)
					.body("No rejected fields found, please contact support.");
		}
		if (result.startsWith("MISSING_")) {
			String field = result.substring("MISSING_".length()).replace("_", " ").toLowerCase();
			return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please provide your " + field + ".");
		}
		return ResponseEntity.ok("Re-application submitted successfully. Your application is under review again.");
	}

	// ===================== ESCALATE TO SUPER ADMIN =====================
	@PostMapping("/escalate-to-super-admin")
	public ResponseEntity<String> escalateToSuperAdmin(@RequestParam String username, @RequestParam String reason) {
		String result = landlordService.escalateToSuperAdmin(username, reason);

		if (result.startsWith("TOO_EARLY:")) {
			String daysRemaining = result.substring("TOO_EARLY:".length());
			return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("You cannot escalate yet. Please wait "
					+ daysRemaining + " more day(s) before escalating to super admin.");
		}

		return switch (result) {
		case "LANDLORD_NOT_FOUND" -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Landlord not found.");
		case "NOT_IN_PENDING_STATE" -> ResponseEntity.status(HttpStatus.BAD_REQUEST)
				.body("You can only escalate when your application is pending or already escalated.");
		case "MISSING_REASON" ->
			ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please provide a reason for escalation.");
		default -> ResponseEntity
				.ok("Escalation submitted successfully. Super Admin has been notified and will review your case.");
		};
	}
// ======================================== Landlord Registration Ends Here ===================================================

//@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@

//=========================================  Tenant Onboarding Starts Here  ===================================================

	// ===================== GET PENDING TENANT REQUESTS =====================
	@GetMapping("/pending-tenants")
	public ResponseEntity<?> getPendingTenants() {
		String username = SecurityContextHolder.getContext().getAuthentication().getName();
		List<tenant_response_dto> result = landlordService.getPendingTenantRequests(username);

		if (result == null)
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Landlord not found.");
		if (result.isEmpty())
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No pending tenant requests.");
		return ResponseEntity.ok(result);
	}

	// ===================== GET APPROVED TENANTS =====================
	@GetMapping("/approved-tenants")
	public ResponseEntity<?> getApprovedTenants() {
		String username = SecurityContextHolder.getContext().getAuthentication().getName();
		List<tenant_response_dto> result = landlordService.getApprovedTenants(username);

		if (result == null)
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Landlord not found.");
		if (result.isEmpty())
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No approved tenants found.");
		return ResponseEntity.ok(result);
	}

	// ===================== REVIEW TENANT FIELDS =====================
	@PutMapping("/review-tenant-fields")
	public ResponseEntity<String> reviewTenantFields(@RequestParam String tenantUsername,
			@RequestBody tenant_field_review_dto dto) {
		String landlordUsername = SecurityContextHolder.getContext().getAuthentication().getName();
		String result = landlordService.reviewTenantFields(tenantUsername, landlordUsername, dto);

		return switch (result) {
		case "LANDLORD_NOT_FOUND" -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Landlord not found.");
		case "TENANT_NOT_FOUND" -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Tenant not found.");
		case "UNAUTHORIZED" ->
			ResponseEntity.status(HttpStatus.FORBIDDEN).body("This tenant does not belong to your landlord code.");
		case "NO_PENDING_REQUEST" ->
			ResponseEntity.status(HttpStatus.BAD_REQUEST).body("This tenant has no pending request.");
		case "ALL_FIELDS_APPROVED" -> ResponseEntity
				.ok("All fields approved. You can now send Terms & Conditions to the tenant via /send-tc endpoint.");
		case "FIELDS_REJECTED" -> ResponseEntity.ok("Selected fields rejected. Tenant has been notified to re-submit.");
		default -> ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Something went wrong.");
		};
	}

	// ====================== SEND FRESH T&C TO TENANT =====================
	@PutMapping("/send-proposal")
	public ResponseEntity<String> sendProposal(
	        @RequestParam String tenantUsername,
	        @RequestBody landlord_send_proposal_dto dto) {

	    String landlordUsername = SecurityContextHolder.getContext().getAuthentication().getName();

	    String result = landlordService.sendLeaseAgreementProposal(
	            tenantUsername, landlordUsername, dto);

	    return switch (result) {
	        case "LANDLORD_NOT_FOUND" -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Landlord not found.");
	        case "TENANT_NOT_FOUND" -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Tenant not found.");
	        case "UNAUTHORIZED" -> ResponseEntity.status(HttpStatus.FORBIDDEN).body("Unauthorized.");
	        case "FIELDS_NOT_APPROVED" -> ResponseEntity.badRequest().body("Approve tenant fields first.");
	        case "MISSING_TERMS" -> ResponseEntity.badRequest().body("Proposal cannot be empty.");
	        case "TC_ALREADY_SENT" -> ResponseEntity.badRequest().body("Proposal already sent.");
	        case "USE_RESEND_TC" -> ResponseEntity.badRequest().body("Use resend proposal.");
	        case "TENANT_ALREADY_APPROVED" -> ResponseEntity.badRequest().body("Tenant already approved.");
	        case "PROPOSAL_LIMIT_EXCEEDED" -> ResponseEntity.badRequest().body("Maximum attempts reached.");
	        case "INVALID_BILLING_VALUE" -> ResponseEntity.badRequest().body("Invalid billing value.");
	        default -> ResponseEntity.ok("Proposal sent successfully.");
	    };
	}

	// ===================== GET T&C STATUS FOR LANDLORD =====================
	@GetMapping("/tenant-tc-status")
	public ResponseEntity<?> getTcStatus(@RequestParam String tenantUsername) {
		String landlordUsername = SecurityContextHolder.getContext().getAuthentication().getName();
		List<tenant_tc_status_dto> result = landlordService.getTcStatusForLandlord(tenantUsername, landlordUsername);

		if (result == null)
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Tenant or landlord not found.");
		if (result.isEmpty())
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No T&C terms found for this tenant.");
		return ResponseEntity.ok(result);
	}

	// ===================== RESEND CORRECTED T&C =====================
	@PutMapping("/resend-tc")
	public ResponseEntity<String> resendCorrectedTc(@RequestParam String tenantUsername,
	                                                @RequestBody landlord_resend_tc_dto dto) {

	    String landlordUsername = SecurityContextHolder.getContext().getAuthentication().getName();

	    String result = landlordService.resendCorrectedTc(tenantUsername, landlordUsername, dto);

	    if (result.startsWith("TC_RESENT_")) {
	        String remaining = result.split("_")[2];
	        return ResponseEntity.ok("Corrected Terms sent successfully. Attempts left: " + remaining);
	    }

	    return switch (result) {

	        case "LANDLORD_NOT_FOUND" ->
	                ResponseEntity.status(HttpStatus.NOT_FOUND).body("Landlord not found.");

	        case "TENANT_NOT_FOUND" ->
	                ResponseEntity.status(HttpStatus.NOT_FOUND).body("Tenant not found.");

	        case "UNAUTHORIZED" ->
	                ResponseEntity.status(HttpStatus.FORBIDDEN)
	                        .body("This tenant does not belong to your landlord code.");

	        case "MISSING_TERMS" ->
	                ResponseEntity.status(HttpStatus.BAD_REQUEST)
	                        .body("Please provide corrected terms or new terms.");

	        case "NOT_IN_PARTIALLY_ACCEPTED_STATE" ->
	                ResponseEntity.status(HttpStatus.BAD_REQUEST)
	                        .body("Tenant is not in negotiation state.");

	        case "TC_NEGOTIATION_FAILED" ->
	                ResponseEntity.status(HttpStatus.BAD_REQUEST)
	                        .body("Agreement failed. Tenant removed.");

	        case "INVALID_BILLING_KEY" ->
	                ResponseEntity.status(HttpStatus.BAD_REQUEST)
	                        .body("Invalid billing key. Use RENT, DEPOSIT, MAINTENANCE, ELECTRICITY.");

	        case "MISSING_TERM_VALUE" ->
	                ResponseEntity.status(HttpStatus.BAD_REQUEST)
	                        .body("Billing terms must include value.");

	        default -> {

	            if (result.startsWith("INVALID_TERM_NUMBER:")) {
	                String num = result.split(":")[1];
	                yield ResponseEntity.status(HttpStatus.BAD_REQUEST)
	                        .body("Term " + num + " is not rejected.");
	            }

	            if (result.startsWith("MISSING_TERM_TEXT:")) {
	                String num = result.split(":")[1];
	                yield ResponseEntity.status(HttpStatus.BAD_REQUEST)
	                        .body("Missing text for term " + num);
	            }

	            if (result.startsWith("MISSING_TERM_TYPE:")) {
	                String num = result.split(":")[1];
	                yield ResponseEntity.status(HttpStatus.BAD_REQUEST)
	                        .body("Missing term type for term " + num);
	            }

	            yield ResponseEntity.ok("Terms resent successfully.");
	        }
	    };
	}

	// ===================== REJECT TENANCY APPLICATION (pre-approval)
	// =====================
	@PutMapping("/reject-application")
	public ResponseEntity<String> rejectApplication(@RequestParam String tenantUsername,
			@RequestParam List<String> rejectedFields) {

		String landlordUsername = SecurityContextHolder.getContext().getAuthentication().getName();
		String result = landlordService.rejectApplication(tenantUsername, landlordUsername, rejectedFields);

		return switch (result) {
		case "LANDLORD_NOT_FOUND" -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Landlord not found.");
		case "TENANT_NOT_FOUND" -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Tenant not found.");
		case "UNAUTHORIZED" ->
			ResponseEntity.status(HttpStatus.FORBIDDEN).body("This tenant does not belong to your landlord code.");
		case "CANNOT_REJECT" -> ResponseEntity.status(HttpStatus.BAD_REQUEST)
				.body("You cannot reject at this stage. If tenant is fully linked use terminate-tenant instead.");
		case "NO_FIELDS_SELECTED" ->
			ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Please select at least one field to reject.");

		default -> ResponseEntity.ok("Tenancy application rejected. Tenant has been notified.");
		};
	}

	// ===================== WITHDRAW APPLICATION =====================
	@DeleteMapping("/withdraw-application")
	public ResponseEntity<String> withdrawApplication(@RequestParam String username) {
		String result = landlordService.withdrawApplication(username);

		return switch (result) {
		case "LANDLORD_NOT_FOUND" -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Landlord not found.");
		case "CANNOT_WITHDRAW" -> ResponseEntity.status(HttpStatus.BAD_REQUEST)
				.body("You cannot withdraw at this stage. Only pending or escalated applications can be withdrawn.");
		default -> ResponseEntity.ok("Application withdrawn successfully. You are free to register again.");
		};
	}
//=========================================  Tenant TENANT Onboarding Ends Here  ==============================================    

//@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@

//========================================== Tenant BILLING API's START =======================================================

	@PostMapping("/activate-tenant-billing")
	public ResponseEntity<String> activateTenantBilling(@RequestBody activate_tenant_billing_dto dto) {

	    String landlordUsername = SecurityContextHolder.getContext()
	            .getAuthentication().getName();

	    String result = landlordService.activateTenantBilling(landlordUsername, dto);

	    return switch (result) {
	        case "TENANT_NOT_FOUND" ->
	                ResponseEntity.status(HttpStatus.NOT_FOUND).body("Tenant not found.");

	        case "TENANT_NOT_APPROVED" ->
	                ResponseEntity.badRequest().body("Tenant is not approved.");

	        case "BILLING_NOT_CONFIGURED" ->
	                ResponseEntity.badRequest().body("Billing not configured yet.");

	        case "BILLING_ALREADY_ACTIVE" ->
	                ResponseEntity.badRequest().body("Billing already active.");

	        case "INVALID_START_DATE" ->
	                ResponseEntity.badRequest().body("Invalid billing start date.");

	        case "LANDLORD_NOT_FOUND" ->
	                ResponseEntity.status(HttpStatus.NOT_FOUND).body("Landlord not found.");

	        case "UNAUTHORIZED" ->
	                ResponseEntity.status(HttpStatus.FORBIDDEN).body("Unauthorized.");

	        case "BILLING_ACTIVATED" ->
	                ResponseEntity.ok("Tenant billing activated successfully.");

	        default ->
	                ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
	                        .body("Something went wrong.");
	    };
	}

	@PostMapping("/generate-single-payer-bill")
	public ResponseEntity<String> generateSinglePayerBill(
	        @RequestParam Long tenantId,
	        @RequestParam Double currentReading) {

	    String landlordUsername = SecurityContextHolder.getContext()
	            .getAuthentication().getName();

	    String result = landlordService.generateSinglePayerBill(
	            landlordUsername, tenantId, currentReading);

	    return switch (result) {

	        case "TENANT_NOT_FOUND" ->
	                ResponseEntity.status(HttpStatus.NOT_FOUND).body("Tenant not found.");

	        case "LANDLORD_NOT_FOUND" ->
	                ResponseEntity.status(HttpStatus.NOT_FOUND).body("Landlord not found.");

	        case "UNAUTHORIZED" ->
	                ResponseEntity.status(HttpStatus.FORBIDDEN).body("Unauthorized.");

	        case "BILLING_NOT_ACTIVATED" ->
	                ResponseEntity.badRequest().body("Activate billing first.");

	        case "INVALID_BILLING_TYPE" ->
	                ResponseEntity.badRequest().body("This tenant is not SINGLE_PAYER.");

	        case "INITIAL_READING_MISSING" ->
	                ResponseEntity.badRequest().body("Initial meter reading missing. Activate billing properly.");

	        case "INVALID_READING" ->
	                ResponseEntity.badRequest().body("Current reading cannot be less than previous reading.");
	                
	        case "BILLING_START_DATE_MISSING" ->
                    ResponseEntity.badRequest().body("Billing start date is missing. Please activate billing properly.");

	        case "BILL_ALREADY_EXISTS" ->
	                ResponseEntity.badRequest().body("Bill already generated for this month.");
	                
	        case "BILLING_NOT_STARTED_FOR_THIS_MONTH" ->
            ResponseEntity.badRequest().body(
                    "Cannot generate bill for a period before tenant onboarding."
            );

	        case "BILL_GENERATED" ->
	                ResponseEntity.ok("Bill generated successfully.");
	                
	        case "BILLING_PERIOD_NOT_COMPLETED" -> {
	            YearMonth billingMonth = YearMonth.now().minusMonths(1);
	            // 🔹 Human-readable month
	            String readableMonth = billingMonth.getMonth()
	                    .getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)
	                    + " " + billingMonth.getYear();
	            // 🔹 Exact allowed date (next month start)
	            LocalDateTime allowedFrom = billingMonth
	                    .plusMonths(1)
	                    .atDay(1)
	                    .atStartOfDay();
	            String allowedDate = allowedFrom.getDayOfMonth() + " "
	                    + allowedFrom.getMonth().getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)
	                    + " " + allowedFrom.getYear()
	                    + " 00:00";
	            yield ResponseEntity.badRequest()
	                    .body("Billing for " + readableMonth +
	                          " can be generated only after " + allowedDate + ".");
	        }

	        default ->
	                ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
	                        .body("Something went wrong.");
	    };
	}
	
	@PostMapping("/search-bills-for-landlord")
	public ResponseEntity<?> searchBills(@RequestBody bill_search_filter_dto filter) {

	    String username = SecurityContextHolder.getContext().getAuthentication().getName();

	    try {
	        return ResponseEntity.ok(
	                landlordService.searchBillsForLandlord(username, filter)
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

	@GetMapping("/tenants-without-bills")
	public ResponseEntity<tenants_without_bills_response_dto> getTenantsWithoutBills(
	        @RequestParam String month,
	        Principal principal
	) {

	    tenants_without_bills_response_dto response =
	            landlordService.getTenantsWithoutBills(principal.getName(), month);

	    return ResponseEntity.ok(response);
	}

//========================================== Tenant Billins API's End   =======================================================

//=========================================== POST ONBOARDING API's START ====================================================

	// ===================== UPDATE TENANT DETAILS =====================
	@PutMapping("/update-tenant-details")
	public ResponseEntity<String> updateTenantDetails(@RequestParam String tenantUsername,
			@RequestBody landlord_tenant_update_dto dto) {
		String landlordUsername = SecurityContextHolder.getContext().getAuthentication().getName();
		String result = landlordService.updateTenantDetails(tenantUsername, landlordUsername, dto);

		return switch (result) {
		case "LANDLORD_NOT_FOUND" -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Landlord not found.");
		case "TENANT_NOT_FOUND" -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Tenant not found.");
		case "UNAUTHORIZED" ->
			ResponseEntity.status(HttpStatus.FORBIDDEN).body("This tenant does not belong to your landlord code.");
		case "TENANT_NOT_APPROVED" -> ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Tenant is not yet approved.");
		default -> ResponseEntity.ok("Tenant details updated successfully.");
		};
	}

	// ===================== TERMINATE TENANT =====================
	@PutMapping("/terminate-tenant")
	public ResponseEntity<String> terminateTenant(@RequestParam String tenantUsername) {

	    String landlordUsername = SecurityContextHolder.getContext()
	            .getAuthentication().getName();

	    String result = landlordService.terminateTenant(tenantUsername, landlordUsername);

	    return switch (result) {

	        case "LANDLORD_NOT_FOUND" ->
	                ResponseEntity.status(HttpStatus.NOT_FOUND).body("Landlord not found.");

	        case "TENANT_NOT_FOUND" ->
	                ResponseEntity.status(HttpStatus.NOT_FOUND).body("Tenant not found.");

	        case "UNAUTHORIZED" ->
	                ResponseEntity.status(HttpStatus.FORBIDDEN)
	                        .body("This tenant does not belong to your landlord code.");

	        case "TENANT_NOT_ACTIVE" ->
	                ResponseEntity.badRequest()
	                        .body("Tenant is not currently active under your property.");
	                
	        case "PENDING_BILLS_EXIST" ->
	        ResponseEntity.status(HttpStatus.CONFLICT)
	            .body("Tenant has pending bills. Clear dues before termination.");

	        case "TENANT_TERMINATED" ->
	                ResponseEntity.ok("Tenant terminated successfully.");
	                
	                

	        default ->
	                ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
	                        .body("Something went wrong.");
	    };
	}

// ===================== GET VACATE REQUESTED TENANTS =====================
	@GetMapping("/vacate-requested-tenants")
	public ResponseEntity<?> getVacateRequestedTenants() {
		String username = SecurityContextHolder.getContext().getAuthentication().getName();
		List<tenant_response_dto> result = landlordService.getVacateRequestedTenants(username);

		if (result == null)
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Landlord not found.");
		if (result.isEmpty())
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No vacate requests found.");
		return ResponseEntity.ok(result);
	}

// ===================== CONFIRM VACATE REQUEST =====================
	@PutMapping("/confirm-vacate")
	public ResponseEntity<String> confirmVacateRequest(@RequestParam String tenantUsername) {
		String landlordUsername = SecurityContextHolder.getContext().getAuthentication().getName();
		String result = landlordService.confirmVacateRequest(tenantUsername, landlordUsername);

		return switch (result) {
		case "LANDLORD_NOT_FOUND" -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Landlord not found.");
		case "TENANT_NOT_FOUND" -> ResponseEntity.status(HttpStatus.NOT_FOUND).body("Tenant not found.");
		case "UNAUTHORIZED" ->
			ResponseEntity.status(HttpStatus.FORBIDDEN).body("This tenant does not belong to your landlord code.");
		case "NO_VACATE_REQUEST" ->
			ResponseEntity.status(HttpStatus.BAD_REQUEST).body("This tenant has not raised a vacate request.");
		default -> ResponseEntity.ok("Vacate request confirmed. Tenant has been detached successfully.");
		};
	}
//=======================================  POST TENANT ONBOARDING API's END  ==================================================

//@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@@

}