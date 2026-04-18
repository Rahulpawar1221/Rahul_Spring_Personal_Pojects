package com.example.new_tenant_management_system.Service;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.criteria.Predicate;

import com.example.new_tenant_management_system.Configuration.jwt_util;
import com.example.new_tenant_management_system.Dto.activate_tenant_billing_dto;
import com.example.new_tenant_management_system.Dto.bill_search_filter_dto;
import com.example.new_tenant_management_system.Dto.landlord_details_dto;
import com.example.new_tenant_management_system.Dto.landlord_register_dto;
import com.example.new_tenant_management_system.Dto.landlord_resend_tc_dto;
import com.example.new_tenant_management_system.Dto.landlord_resend_tc_item_dto;
import com.example.new_tenant_management_system.Dto.landlord_send_proposal_dto;
import com.example.new_tenant_management_system.Dto.landlord_send_tc_dto;
import com.example.new_tenant_management_system.Dto.landlord_tenant_update_dto;
import com.example.new_tenant_management_system.Dto.landlord_track_application_dto;
import com.example.new_tenant_management_system.Dto.proposal_item_dto;
import com.example.new_tenant_management_system.Dto.tenant_bill_summary_dto;
import com.example.new_tenant_management_system.Dto.tenant_field_review_dto;
import com.example.new_tenant_management_system.Dto.tenant_response_dto;
import com.example.new_tenant_management_system.Dto.tenant_tc_status_dto;
import com.example.new_tenant_management_system.Dto.tenants_without_bills_response_dto;
import com.example.new_tenant_management_system.Entity.LandlordApprovalStatus;
import com.example.new_tenant_management_system.Entity.Roles;
import com.example.new_tenant_management_system.Entity.TenantRequestStatus;
import com.example.new_tenant_management_system.Entity.TermStatus;
import com.example.new_tenant_management_system.Entity.bill_entity;
import com.example.new_tenant_management_system.Entity.bill_item_entity;
import com.example.new_tenant_management_system.Entity.electricity_reading_entity;
import com.example.new_tenant_management_system.Entity.landlord_entity;
import com.example.new_tenant_management_system.Entity.lease_agreement_entity;
import com.example.new_tenant_management_system.Entity.payment_entity;
import com.example.new_tenant_management_system.Entity.tenant_entity;
import com.example.new_tenant_management_system.Entity.tenant_tc_responses;
import com.example.new_tenant_management_system.Entity.user_entity;
import com.example.new_tenant_management_system.Enums.BillItemType;
import com.example.new_tenant_management_system.Enums.BillStatus;
import com.example.new_tenant_management_system.Enums.BillingType;
import com.example.new_tenant_management_system.Enums.PaymentStatus;
import com.example.new_tenant_management_system.Enums.TenantType;
import com.example.new_tenant_management_system.Enums.TermType;
import com.example.new_tenant_management_system.Repository.bill_item_repository;
import com.example.new_tenant_management_system.Repository.bill_repository;
import com.example.new_tenant_management_system.Repository.bill_search_filter_repository;
import com.example.new_tenant_management_system.Repository.electricity_reading_repository;
import com.example.new_tenant_management_system.Repository.landlord_repository;
import com.example.new_tenant_management_system.Repository.lease_agreement_repository;
import com.example.new_tenant_management_system.Repository.payment_repository;
import com.example.new_tenant_management_system.Repository.super_admin_repository;
import com.example.new_tenant_management_system.Repository.tenant_landlord_identity_link_repository;
import com.example.new_tenant_management_system.Repository.tenant_repository;
import com.example.new_tenant_management_system.Repository.tenant_tc_responses_repository;
import com.example.new_tenant_management_system.Repository.user_repository;
import java.time.temporal.ChronoUnit;

@Service
public class landlord_service {

	@Autowired
	private landlord_repository landlordRepository;

	@Autowired
	private user_repository userRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JavaMailSender mailSender;

	@Autowired
	private tenant_repository tenantRepository;

	@Autowired
	private tenant_service tenantService;

	@Autowired
	private tenant_tc_responses_repository tcResponsesRepository;

	@Autowired
	private super_admin_repository superAdminRepository;

	@Autowired
	private tenant_landlord_identity_link_repository identityRepository;

	@Autowired
	private jwt_util jwtUtil;

	@Autowired
	private lease_agreement_repository leaseRepo;

	@Autowired
	private electricity_reading_repository readingRepo;

	@Autowired
	private bill_repository billRepo;

	@Autowired
	private bill_item_repository itemRepo;

	@Autowired
	private bill_search_filter_repository billSearchFilterRepository;

	@Autowired
	private payment_repository paymentRepository;

	// ============================================== SCHEDULERS
	// ==============================================
//    @Transactional
//    public void deleteExpiredUnverifiedLandlords() {
//        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(15);
//        landlordRepository.deleteExpiredUnverifiedLandlords(cutoff);
//    }
//
//    @Transactional
//    public void deleteExpiredRejectedLandlords() {
//        LocalDateTime cutoff = LocalDateTime.now().minusDays(3);
//        landlordRepository.deleteExpiredRejectedLandlords(cutoff);
//    }

//============================== Landlord registration starts here ==========================================   

//          ================= SCREEN Send OTP  =================
	@Transactional
	public String sendOtp(String email) {

		if (email == null || email.isBlank())
			return "MISSING_EMAIL";

		email = email.trim().toLowerCase();

		user_entity user = userRepository.findByEmail(email).orElse(null);

		if (user != null && user.getRole() == Roles.TENANT) {
			return "ACCOUNT_EXISTS_AS_TENANT";
		}

		if (user != null && user.isEmail_verified() && user.isRegistration_completed()) {
			return "USER_ALREADY_REGISTERED";
		}

		if (user == null) {
			user = new user_entity();
			user.setEmail(email);
			user.setRole(Roles.LANDLORD);
			user.setCreated_at(LocalDateTime.now());
			user.setOtp_resend_count(0);
		}

		if (user.getOtp_resend_count() >= 3)
			return "OTP_LIMIT_REACHED";

		if (user.getOtp_expiry() != null && LocalDateTime.now().isBefore(user.getOtp_expiry())) {
			return "OTP_ALREADY_SENT";
		}

		String plainOtp = generateOtp();

		user.setOtp(passwordEncoder.encode(plainOtp));
		user.setOtp_expiry(LocalDateTime.now().plusMinutes(3));
		user.setOtp_resend_count(user.getOtp_resend_count() + 1);

		userRepository.save(user);
		sendOtpEmail(email, plainOtp);

		return user.getOtp_resend_count() == 1 ? "OTP_SENT" : "OTP_RESENT";
	}

//    		===================== VERIFY OTP =====================
	@Transactional
	public String verifyOtp(String email, String otp) {

		email = email.trim().toLowerCase();

		user_entity user = userRepository.findByEmail(email).orElse(null);
		if (user == null)
			return "USER_NOT_FOUND";

		if (user.isEmail_verified())
			return "ALREADY_VERIFIED";

		if (user.getOtp_expiry() == null || LocalDateTime.now().isAfter(user.getOtp_expiry())) {
			return "OTP_EXPIRED";
		}

		if (!passwordEncoder.matches(otp, user.getOtp()))
			return "INVALID_OTP";

		user.setEmail_verified(true);
		user.setVerified(true);
		user.setOtp(null);
		user.setOtp_expiry(null);

		String token = jwtUtil.generateRegistrationToken(email);

		user.setRegistration_token(token);
		user.setRegistration_token_expiry(LocalDateTime.now().plusMinutes(15));

		userRepository.save(user);

		return "OTP_VERIFIED:" + token;
	}

//    		===================== COMPLETE REGISTRATION =====================
	@Transactional
	public String completeRegistration(landlord_register_dto dto, String token) {

		String email = jwtUtil.extractUsername(token);
		email = email == null ? null : email.replaceAll("\\s+", "").toLowerCase();
		System.out.println("EMAIL FROM TOKEN: [" + email + "]");

		if (!jwtUtil.validateRegistrationToken(token, email))
			return "INVALID_TOKEN";

		user_entity user = userRepository.findByEmail(email).orElse(null);
		if (user == null)
			return "USER_NOT_FOUND";

		if (!user.isEmail_verified())
			return "EMAIL_NOT_VERIFIED";

		if (user.isRegistration_completed())
			return "ALREADY_REGISTERED";

		if (userRepository.existsByUsername(dto.getUsername()))
			return "USERNAME_TAKEN";

		user.setUsername(dto.getUsername().trim());
		user.setPassword(passwordEncoder.encode(dto.getPassword()));
		user.setRegistration_completed(true);

		// clear old token
		user.setRegistration_token(null);
		user.setRegistration_token_expiry(null);

		String nextToken = jwtUtil.generateSubmitLandlordDetailsToken(email);

		user.setSubmitLandlordDetailsToken(nextToken);
		user.setSubmitLandlordDetailsTokenExpiry(LocalDateTime.now().plusMinutes(15));

		userRepository.save(user);

		return "SUBMIT_DETAILS_TOKEN:" + nextToken;
	}

//    		===================== SUBMIT DETAILS =====================
	@Transactional
	public String submitDetails(landlord_details_dto dto, String token) {

		String email = jwtUtil.extractUsername(token);
		email = email == null ? null : email.replaceAll("\\s+", "").toLowerCase();

		if (!jwtUtil.validateSubmitLandlordDetailsToken(token, email))
			return "INVALID_TOKEN";

		user_entity user = userRepository.findByEmail(email).orElse(null);
		if (user == null)
			return "USER_NOT_FOUND";

		if (!user.isRegistration_completed())
			return "REGISTRATION_INCOMPLETE";

		if (landlordRepository.findByUser(user).isPresent())
			return "DETAILS_ALREADY_SUBMITTED";

		landlord_entity landlord = new landlord_entity();
		landlord.setUser(user);
		landlord.setUsername(user.getUsername());
		landlord.setEmail(user.getEmail());
		landlord.setPassword(user.getPassword());
		landlord.setCreated_at(LocalDateTime.now());

		landlord.setFull_name(dto.getFull_name());
		landlord.setPhone_number(dto.getPhone_number());
		landlord.setAadhar_number(dto.getAadhar_number());
		landlord.setPan_number(dto.getPan_number());
		landlord.setProperty_address(dto.getProperty_address());
		landlord.setCity(dto.getCity());
		landlord.setState(dto.getState());
		landlord.setPincode(dto.getPincode());
		landlord.setProperty_type(dto.getProperty_type());
		landlord.setApproval_status(LandlordApprovalStatus.PENDING);
		landlord.setVerified(true);

		landlordRepository.save(landlord);

		// clear token after use
		user.setSubmitLandlordDetailsToken(null);
		user.setSubmitLandlordDetailsTokenExpiry(null);
		user.setOtp_resend_count(0);

		userRepository.save(user);

		return "LANDLORD_REGISTERED_SUCCESSFULLY";
	}

//    		=====================Landlord track application.===================
	public landlord_track_application_dto trackApplication(String usernameOrEmail) {

		landlord_entity landlord = landlordRepository.findByUsername(usernameOrEmail)
				.orElse(landlordRepository.findByEmail(usernameOrEmail).orElse(null));

		if (landlord == null)
			return null;

		Map<String, String> fieldStatus = new HashMap<>();

		List<String> allFields = List.of("full_name", "phone_number", "aadhar_number", "pan_number", "property_address",
				"city", "state", "pincode", "property_type");

		// 🟡 FIRST TIME → ALL PENDING
		if (landlord.getApproval_status() == LandlordApprovalStatus.PENDING && landlord.getRejected_fields() == null) {

			for (String field : allFields) {
				fieldStatus.put(field, "PENDING");
			}
		}

		// 🔴 REJECTED CASE
		else if (landlord.getApproval_status() == LandlordApprovalStatus.REJECTED
				&& landlord.getRejected_fields() != null) {

			List<String> rejected = List.of(landlord.getRejected_fields().split(","));

			for (String field : allFields) {
				if (rejected.contains(field)) {
					fieldStatus.put(field, "NEEDS_CORRECTION");
				} else {
					fieldStatus.put(field, "ACCEPTED");
				}
			}
		}

		// 🔁 RE-APPLIED CASE
		else if (landlord.getApproval_status() == LandlordApprovalStatus.PENDING
				&& landlord.getRejected_fields() != null && landlord.getRejected_fields().startsWith("UNDER_REVIEW:")) {

			List<String> pendingFields = List.of(landlord.getRejected_fields().replace("UNDER_REVIEW:", "").split(","));

			for (String field : allFields) {
				if (pendingFields.contains(field)) {
					fieldStatus.put(field, "PENDING");
				} else {
					fieldStatus.put(field, "ACCEPTED");
				}
			}
		}

		landlord_track_application_dto dto = new landlord_track_application_dto(landlord);
		dto.setField_status(fieldStatus);

		return dto;
	}

//  ===================== APPROVE LANDLORD (Admin) =====================
	@Transactional
	public String approveLandlord(String username, String approvedBy) {

		landlord_entity landlord = landlordRepository.findByUsername(username).orElse(null);
		if (landlord == null)
			return "LANDLORD_NOT_FOUND";
		if (landlord.getApproval_status() == LandlordApprovalStatus.APPROVED)
			return "ALREADY_APPROVED";

		String landlordCode = "LLC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

		landlord.setApproval_status(LandlordApprovalStatus.APPROVED);
		landlord.setApproved_by(approvedBy);
		landlord.setApproved_at(LocalDateTime.now());
		landlord.setLandlord_code(landlordCode);
		landlord.setRejected_reason(null);
		landlord.setRejected_fields(null);
		landlord.setRejected_at(null);
		landlordRepository.save(landlord);

		user_entity user = userRepository.findByUsername(username).orElse(null);
		if (user != null) {
			user.setRole(Roles.LANDLORD);
			userRepository.save(user);
		}

		sendApprovalEmail(landlord.getEmail(), landlord.getUsername(), landlordCode);
		return "LANDLORD_APPROVED";
	}

//  ===================== REJECT LANDLORD (Admin) =====================
	@Transactional
	public String rejectLandlord(String username, String rejectedReason, List<String> rejectedFields,
			String rejectedBy) {

		landlord_entity landlord = landlordRepository.findByUsername(username).orElse(null);
		if (landlord == null)
			return "LANDLORD_NOT_FOUND";
		if (landlord.getApproval_status() == LandlordApprovalStatus.REJECTED)
			return "ALREADY_REJECTED";

		String rejectedFieldsString = String.join(",", rejectedFields);

		landlord.setApproval_status(LandlordApprovalStatus.REJECTED);
		landlord.setRejected_reason(rejectedReason);
		landlord.setRejected_fields(rejectedFieldsString);
		landlord.setApproved_by(rejectedBy);
		landlord.setApproved_at(LocalDateTime.now());
		landlord.setRejected_at(LocalDateTime.now());
		landlordRepository.save(landlord);

		sendRejectionEmail(landlord.getEmail(), landlord.getUsername(), rejectedReason, rejectedFields);
		return "LANDLORD_REJECTED";
	}

//  ===================== RE-APPLY AFTER REJECTION =====================
	@Transactional
	public String reApply(String username, landlord_details_dto dto) {

		landlord_entity landlord = landlordRepository.findByUsername(username).orElse(null);
		if (landlord == null)
			return "LANDLORD_NOT_FOUND";

		if (landlord.getApproval_status() != LandlordApprovalStatus.REJECTED)
			return "NOT_REJECTED";

		if (landlord.getRejected_fields() == null || landlord.getRejected_fields().isBlank())
			return "NO_REJECTED_FIELDS_FOUND";

		List<String> rejectedFields = List.of(landlord.getRejected_fields().split(","));
		List<String> correctedFields = new ArrayList<>();
		List<String> stillInvalidFields = new ArrayList<>();

		for (String field : rejectedFields) {

			field = field.trim();

			switch (field) {

			case "full_name" -> {
				if (dto.getFull_name() == null || dto.getFull_name().isBlank())
					stillInvalidFields.add(field);
				else {
					landlord.setFull_name(dto.getFull_name());
					correctedFields.add(field);
				}
			}

			case "phone_number" -> {
				if (dto.getPhone_number() == null || dto.getPhone_number().isBlank())
					stillInvalidFields.add(field);
				else {
					landlord.setPhone_number(dto.getPhone_number());
					correctedFields.add(field);
				}
			}

			case "aadhar_number" -> {
				if (dto.getAadhar_number() == null || dto.getAadhar_number().isBlank())
					stillInvalidFields.add(field);
				else {
					landlord.setAadhar_number(dto.getAadhar_number());
					correctedFields.add(field);
				}
			}

			case "pan_number" -> {
				if (dto.getPan_number() == null || dto.getPan_number().isBlank())
					stillInvalidFields.add(field);
				else {
					landlord.setPan_number(dto.getPan_number());
					correctedFields.add(field);
				}
			}

			case "property_address" -> {
				if (dto.getProperty_address() == null || dto.getProperty_address().isBlank())
					stillInvalidFields.add(field);
				else {
					landlord.setProperty_address(dto.getProperty_address());
					correctedFields.add(field);
				}
			}

			case "city" -> {
				if (dto.getCity() == null || dto.getCity().isBlank())
					stillInvalidFields.add(field);
				else {
					landlord.setCity(dto.getCity());
					correctedFields.add(field);
				}
			}

			case "state" -> {
				if (dto.getState() == null || dto.getState().isBlank())
					stillInvalidFields.add(field);
				else {
					landlord.setState(dto.getState());
					correctedFields.add(field);
				}
			}

			case "pincode" -> {
				if (dto.getPincode() == null || dto.getPincode().isBlank())
					stillInvalidFields.add(field);
				else {
					landlord.setPincode(dto.getPincode());
					correctedFields.add(field);
				}
			}

			case "property_type" -> {
				if (dto.getProperty_type() == null || dto.getProperty_type().isBlank())
					stillInvalidFields.add(field);
				else {
					landlord.setProperty_type(dto.getProperty_type());
					correctedFields.add(field);
				}
			}
			}
		}

		// 🔥 CORE LOGIC

		if (!stillInvalidFields.isEmpty()) {
			// Still rejected
			landlord.setRejected_fields(String.join(",", stillInvalidFields));
			landlord.setApproval_status(LandlordApprovalStatus.REJECTED);
		} else {
			// Sent for review again
			landlord.setApproval_status(LandlordApprovalStatus.PENDING);

			// 🔥 STORE WHICH FIELDS ARE UNDER REVIEW
			landlord.setRejected_fields("UNDER_REVIEW:" + String.join(",", correctedFields));
		}

		landlord.setRejected_reason(null);
		landlord.setRejected_at(null);
		landlord.setApproved_at(null);
		landlord.setApproved_by(null);

		landlordRepository.save(landlord);

		return "REAPPLIED_SUCCESS";
	}
//====================================== Landlord Registration End Here ==================================================

//====================================== Tenant onboarding starts here ===================================================

//  ===================== REVIEW TENANT FIELDS =====================
	@Transactional
	public String reviewTenantFields(String tenantUsername, String landlordUsername, tenant_field_review_dto dto) {

		landlord_entity landlord = landlordRepository.findByUsername(landlordUsername).orElse(null);
		if (landlord == null)
			return "LANDLORD_NOT_FOUND";

		tenant_entity tenant = tenantRepository.findByUsername(tenantUsername).orElse(null);
		if (tenant == null)
			return "TENANT_NOT_FOUND";

		if (tenant.getLandlord_code() == null || !tenant.getLandlord_code().equals(landlord.getLandlord_code())) {
			return "UNAUTHORIZED";
		}

		if (tenant.getRequest_status() != TenantRequestStatus.PENDING)
			return "NO_PENDING_REQUEST";

		// 🔥 ALLOWED FIELDS (STRICT)
		List<String> allowedFields = List.of("full_name", "phone_number", "aadhar_number", "pan_number",
				"permanent_address", "permanent_city", "permanent_state", "permanent_pincode");

		List<String> rejectedFields = dto.getRejected_fields();

		if (rejectedFields != null) {
			rejectedFields = rejectedFields.stream().filter(f -> f != null && !f.isBlank()).map(String::trim)
					.map(String::toLowerCase).distinct().toList();

			// ❗ VALIDATION
			for (String field : rejectedFields) {
				if (!allowedFields.contains(field)) {
					return "INVALID_FIELD";
				}
			}
		}

		// =========================
		// ✅ ALL APPROVED
		// =========================
		if (rejectedFields == null || rejectedFields.isEmpty()) {

			tenant.setRequest_status(TenantRequestStatus.ALL_FIELDS_APPROVED);
			tenant.setRejected_fields(null);
			tenant.setRejected_reasons(null);
			tenant.setRejected_at(null);
			tenant.setTc_resend_count(0);

			tenantRepository.save(tenant);

			return "ALL_FIELDS_APPROVED";
		}

		// =========================
		// ❌ REJECTED
		// =========================
		List<String> reasons = new ArrayList<>();

		for (String field : rejectedFields) {
			reasons.add(getRejectionReason(field)); // 🔥 HARDCODED MESSAGE
		}

		String combinedReasons = String.join("\n", reasons);
		String rejectedFieldsString = String.join(",", rejectedFields);

		tenant.setRequest_status(TenantRequestStatus.FIELDS_REJECTED);
		tenant.setRejected_fields(rejectedFieldsString);
		tenant.setRejected_reasons(combinedReasons);
		tenant.setRejected_at(LocalDateTime.now());

		tenantRepository.save(tenant);

		try {
			tenantService.sendFieldsRejectedEmail(tenant.getEmail(), tenant.getUsername(), landlord.getFull_name(),
					combinedReasons);
		} catch (Exception e) {
			System.err.println("Email failed: " + e.getMessage());
		}

		return "FIELDS_REJECTED";
	}

//  ===================== SEND FRESH T&C TO TENANT =====================
	@Transactional
	public String sendLeaseAgreementProposal(String tenantUsername, String landlordUsername,
			landlord_send_proposal_dto dto) {

		landlord_entity landlord = landlordRepository.findByUsername(landlordUsername).orElse(null);
		if (landlord == null)
			return "LANDLORD_NOT_FOUND";

		tenant_entity tenant = tenantRepository.findByUsername(tenantUsername).orElse(null);
		if (tenant == null)
			return "TENANT_NOT_FOUND";

		if (tenant.getLandlord_code() == null || !tenant.getLandlord_code().equals(landlord.getLandlord_code()))
			return "UNAUTHORIZED";

		if (tenant.getRequest_status() == TenantRequestStatus.TERMS_PENDING)
			return "TC_ALREADY_SENT";

		if (tenant.getRequest_status() != TenantRequestStatus.ALL_FIELDS_APPROVED)
			return "FIELDS_NOT_APPROVED";

		if (tenant.getRequest_status() == TenantRequestStatus.TERMS_PARTIALLY_ACCEPTED)
			return "USE_RESEND_TC";

		if (tenant.getRequest_status() == TenantRequestStatus.APPROVED)
			return "TENANT_ALREADY_APPROVED";

		if (dto.getItems() == null || dto.getItems().isEmpty())
			return "MISSING_TERMS";

		// 🔥 FIX: DO NOT INCREMENT HERE
		if (tenant.getTc_resend_count() == null) {
			tenant.setTc_resend_count(0);
		}

		tcResponsesRepository.deleteByTenantUsernameAndLandlordCode(tenantUsername, landlord.getLandlord_code());

		int termNumber = 1;

		for (proposal_item_dto item : dto.getItems()) {

			if (item.getTerm_text() == null || item.getTerm_text().isBlank())
				continue;

			// 🔥 BILLING VALIDATION
			if (item.getTerm_type() == TermType.BILLING) {

				if (item.getValue() == null)
					return "INVALID_BILLING_VALUE";

				List<String> allowedKeys = List.of("RENT", "DEPOSIT", "MAINTENANCE", "ELECTRICITY");

				if (!allowedKeys.contains(item.getTerm_text())) {
					return "INVALID_BILLING_KEY";
				}
			}

			tenant_tc_responses term = new tenant_tc_responses();

			term.setTenant(tenant);
			term.setTenant_username(tenant.getUsername());
			term.setLandlord_code(landlord.getLandlord_code());
			term.setTerm_number(termNumber++);
			term.setTerm_text(item.getTerm_text());
			term.setTerm_type(item.getTerm_type());
			term.setTerm_value(item.getValue());
			term.setTerm_status(TermStatus.PENDING);

			tcResponsesRepository.save(term);
		}

		tenant.setRequest_status(TenantRequestStatus.TERMS_PENDING);
		tenant.setTc_response_deadline(LocalDateTime.now().plusDays(3));
		tenant.setTerms_conditions_snapshot(null);
		tenant.setBilling_details_snapshot(null);

		tenantRepository.save(tenant);

		return "PROPOSAL_SENT";
	}

//  ===================== GET TC STATUS FOR LANDLORD =====================
	public List<tenant_tc_status_dto> getTcStatusForLandlord(String tenantUsername, String landlordUsername) {

		landlord_entity landlord = landlordRepository.findByUsername(landlordUsername).orElse(null);
		if (landlord == null)
			return null;

		tenant_entity tenant = tenantRepository.findByUsername(tenantUsername).orElse(null);
		if (tenant == null)
			return null;

		if (tenant.getLandlord_code() == null || !tenant.getLandlord_code().equals(landlord.getLandlord_code()))
			return null;

		List<tenant_tc_responses> terms = tcResponsesRepository.findAllByTenantAndLandlord(tenantUsername,
				landlord.getLandlord_code());

		return terms.stream().map(tenant_tc_status_dto::new).collect(Collectors.toList());
	}

//  ===================== RESEND CORRECTED T&C =====================
	@Transactional
	public String resendCorrectedTc(String tenantUsername, String landlordUsername, landlord_resend_tc_dto dto) {

		landlord_entity landlord = landlordRepository.findByUsername(landlordUsername).orElse(null);
		if (landlord == null)
			return "LANDLORD_NOT_FOUND";

		tenant_entity tenant = tenantRepository.findByUsername(tenantUsername).orElse(null);
		if (tenant == null)
			return "TENANT_NOT_FOUND";

		if (tenant.getLandlord_code() == null || !tenant.getLandlord_code().equals(landlord.getLandlord_code()))
			return "UNAUTHORIZED";

		if (tenant.getRequest_status() != TenantRequestStatus.TERMS_PARTIALLY_ACCEPTED)
			return "NOT_IN_PARTIALLY_ACCEPTED_STATE";

		int count = tenant.getTc_resend_count() == null ? 0 : tenant.getTc_resend_count();

		if (count >= 3) {
			tcResponsesRepository.deleteByTenantUsernameAndLandlordCode(tenant.getUsername(),
					tenant.getLandlord_code());

			tenantRepository.delete(tenant);
			return "TC_NEGOTIATION_FAILED";
		}

		int remaining = 3 - count;

		if ((dto.getCorrected_terms() == null || dto.getCorrected_terms().isEmpty())
				&& (dto.getNew_terms() == null || dto.getNew_terms().isEmpty()))
			return "MISSING_TERMS";

		tenant.setTc_resend_count(count + 1);

		// 🔥 FETCH ONLY REJECTED TERMS
		List<tenant_tc_responses> rejectedTerms = tcResponsesRepository
				.findByTenantUsernameAndLandlordCode(tenantUsername, landlord.getLandlord_code()).stream()
				.filter(t -> t.getTerm_status() == TermStatus.REJECTED).collect(Collectors.toList());

		Map<Integer, tenant_tc_responses> rejectedMap = new HashMap<>();
		for (tenant_tc_responses term : rejectedTerms) {
			rejectedMap.put(term.getTerm_number(), term);
		}

		// 🔥 UPDATE CORRECTED TERMS (WITH BILLING SUPPORT)
		if (dto.getCorrected_terms() != null) {

			for (landlord_resend_tc_item_dto corrected : dto.getCorrected_terms()) {

				tenant_tc_responses term = rejectedMap.get(corrected.getTerm_number());

				if (term == null)
					return "INVALID_TERM_NUMBER:" + corrected.getTerm_number();

				if (corrected.getTerm_text() == null || corrected.getTerm_text().isBlank())
					return "MISSING_TERM_TEXT:" + corrected.getTerm_number();

				if (corrected.getTerm_type() == null)
					return "MISSING_TERM_TYPE:" + corrected.getTerm_number();

				// 🔥 UPDATE TEXT
				term.setTerm_text(corrected.getTerm_text());

				// 🔥 BILLING FIX
				if (corrected.getTerm_type() == TermType.BILLING) {

					if (corrected.getValue() == null)
						return "MISSING_TERM_VALUE:" + corrected.getTerm_number();

					List<String> allowedKeys = List.of("RENT", "DEPOSIT", "MAINTENANCE", "ELECTRICITY");

					if (!allowedKeys.contains(corrected.getTerm_text()))
						return "INVALID_BILLING_KEY";

					term.setTerm_value(corrected.getValue());
				}

				term.setTerm_status(TermStatus.PENDING);
				term.setResponded_at(null);

				tcResponsesRepository.save(term);
			}
		}

		// 🔥 ADD NEW TERMS (SUPPORT BOTH TNC + BILLING)
		if (dto.getNew_terms() != null && !dto.getNew_terms().isEmpty()) {

			List<tenant_tc_responses> allTerms = tcResponsesRepository.findAllByTenantAndLandlord(tenantUsername,
					landlord.getLandlord_code());

			int maxTermNumber = allTerms.stream().mapToInt(tenant_tc_responses::getTerm_number).max().orElse(0);

			int termCounter = maxTermNumber + 1;

			for (landlord_resend_tc_item_dto newItem : dto.getNew_terms()) {

				if (newItem.getTerm_text() == null || newItem.getTerm_text().isBlank())
					continue;

				tenant_tc_responses newTerm = new tenant_tc_responses();
				newTerm.setTenant(tenant);
				newTerm.setTenant_username(tenantUsername);
				newTerm.setLandlord_code(landlord.getLandlord_code());
				newTerm.setTerm_number(termCounter++);
				newTerm.setTerm_text(newItem.getTerm_text());
				newTerm.setTerm_type(newItem.getTerm_type());
				newTerm.setTerm_status(TermStatus.PENDING);

				if (newItem.getTerm_type() == TermType.BILLING) {

					if (newItem.getValue() == null)
						return "MISSING_TERM_VALUE";

					newTerm.setTerm_value(newItem.getValue());
				}

				tcResponsesRepository.save(newTerm);
			}
		}

		tenant.setRequest_status(TenantRequestStatus.TERMS_PENDING);
		tenant.setTc_response_deadline(LocalDateTime.now().plusDays(3));

		tenantRepository.save(tenant);

		List<tenant_tc_responses> allUpdatedTerms = tcResponsesRepository.findAllByTenantAndLandlord(tenantUsername,
				landlord.getLandlord_code());

		tenantService.sendTcEmail(tenant.getEmail(), tenant.getUsername(), landlord.getFull_name(), allUpdatedTerms);

		return "TC_RESENT_" + remaining;
	}
//=========================================== Tenant Onboarding end here =====================================================

//=========================================== Tenant Billing Starts Here =====================================================

	@Transactional
	public String activateTenantBilling(String landlordUsername, activate_tenant_billing_dto dto) {

		if (dto == null || dto.getTenant_id() == null || dto.getTenant_type() == null)
			return "INVALID_REQUEST";

		if (dto.getStart_date() == null || dto.getInitial_meter_reading() == null)
			return "INVALID_INPUT";

		landlord_entity landlord = landlordRepository.findByUsername(landlordUsername).orElse(null);
		if (landlord == null)
			return "LANDLORD_NOT_FOUND";

		tenant_entity tenant = tenantRepository.findById(dto.getTenant_id()).orElse(null);
		if (tenant == null)
			return "TENANT_NOT_FOUND";

		if (!tenant.getLandlord_code().equals(landlord.getLandlord_code()))
			return "UNAUTHORIZED";

		if (tenant.getRequest_status() != TenantRequestStatus.APPROVED)
			return "TENANT_NOT_APPROVED";

		if (!tenant.getBilling_configured())
			return "BILLING_NOT_CONFIGURED";

		if (tenant.getBilling_active())
			return "BILLING_ALREADY_ACTIVE";

		tenant.setTenant_type(dto.getTenant_type());

		BillingType billingType = switch (dto.getTenant_type()) {
		case FAMILY -> BillingType.SINGLE_PAYER;
		case BACHELOR -> BillingType.SHARED_SPLIT;
		case PG -> BillingType.FIXED_PER_TENANT;
		};

		tenant.setBilling_type(billingType);

		tenant.setBilling_active(true);
		tenant.setBilling_start_date(dto.getStart_date());
		tenant.setBilling_activated_at(LocalDateTime.now());

		// 🔥 IMPORTANT
		tenant.setInitial_meter_reading(dto.getInitial_meter_reading());

		tenantRepository.save(tenant);

		return "BILLING_ACTIVATED";
	}

	// ================= ====================
	@Transactional
	public String generateSinglePayerBill(String landlordUsername, Long tenantId, Double currentReading) {

	    // ================= VALIDATION =================

	    landlord_entity landlord = landlordRepository.findByUsername(landlordUsername).orElse(null);
	    if (landlord == null) return "LANDLORD_NOT_FOUND";

	    tenant_entity tenant = tenantRepository.findById(tenantId).orElse(null);
	    if (tenant == null) return "TENANT_NOT_FOUND";

	    if (!tenant.getLandlord_code().equals(landlord.getLandlord_code()))
	        return "UNAUTHORIZED";

	    if (!tenant.getBilling_active())
	        return "BILLING_NOT_ACTIVATED";
	    
	    if (tenant.getBilling_start_date() == null) {
	        return "BILLING_START_DATE_MISSING";
	    }

	    if (tenant.getBilling_type() != BillingType.SINGLE_PAYER)
	        return "INVALID_BILLING_TYPE";

	    if (currentReading == null)
	        return "INVALID_READING";

	    // ================= BILLING MONTH =================

	    YearMonth billingMonth = YearMonth.now().minusMonths(1);
	    String monthStr = billingMonth.toString();
	    
//	    YearMonth billingStartMonth = YearMonth.from(tenant.getBilling_start_date());
//
//	    if (billingMonth.isBefore(billingStartMonth)) {
//	        return "BILLING_NOT_STARTED_FOR_THIS_MONTH";
//	    }

	    // 🔥 BLOCK EARLY BILL GENERATION
	    LocalDateTime now = LocalDateTime.now();
	    LocalDateTime endOfBillingMonth = billingMonth.atEndOfMonth().atTime(23, 59, 59);

	    if (now.isBefore(endOfBillingMonth.plusSeconds(1))) {
	        return "BILLING_PERIOD_NOT_COMPLETED";
	    }

	    // 🔥 PREVENT DUPLICATE BILL
	    if (billRepo.findByTenantAndBillingMonth(tenant, monthStr).isPresent())
	        return "BILL_ALREADY_EXISTS";

	    lease_agreement_entity agreement = leaseRepo.findByTenant(tenant).orElse(null);
	    if (agreement == null) return "NO_AGREEMENT";

	    // ================= ELECTRICITY LOGIC =================

	    Optional<electricity_reading_entity> lastReadingOpt =
	            readingRepo.findTopByTenantIdOrderByReadingDateDesc(tenantId);

	    double previousReading;

	    if (lastReadingOpt.isEmpty()) {
	        // 🔥 FIRST BILL
	        if (tenant.getInitial_meter_reading() == null)
	            return "INITIAL_READING_MISSING";

	        previousReading = tenant.getInitial_meter_reading();
	    } else {
	        // 🔥 ROLLING SYSTEM
	        previousReading = lastReadingOpt.get().getCurrent_reading();
	    }

	    if (currentReading < previousReading)
	        return "INVALID_READING";

	    double units = currentReading - previousReading;

	    double rate = agreement.getElectricity_rate();
	    double electricityAmount = units * rate;

	    // ================= SAVE ELECTRICITY READING =================

	    electricity_reading_entity reading = new electricity_reading_entity();
	    reading.setTenantId(tenantId);
	    reading.setPrevious_reading(previousReading);
	    reading.setCurrent_reading(currentReading);
	    reading.setUnits_consumed(units);
	    reading.setReadingDate(LocalDateTime.now());

	    readingRepo.save(reading);

	    // ================= RENT + MAINTENANCE =================

	    double rent = agreement.getRent_amount();
	    double maintenance = agreement.getMaintenance_amount();

	    LocalDateTime start = tenant.getBilling_start_date();

	    // 🔥 PRORATE FIRST MONTH
	    if (start != null &&
	        start.getYear() == billingMonth.getYear() &&
	        start.getMonthValue() == billingMonth.getMonthValue()) {

	        int daysInMonth = billingMonth.lengthOfMonth();
	        int daysStayed = daysInMonth - start.getDayOfMonth() + 1;

	        rent = (rent / daysInMonth) * daysStayed;
	        maintenance = (maintenance / daysInMonth) * daysStayed;
	    }

	    // ================= TOTAL =================

	    double total = rent + maintenance + electricityAmount;

	    // ================= CREATE BILL =================

	    bill_entity bill = new bill_entity();
	    bill.setTenant(tenant);
	    bill.setBillingMonth(monthStr);
	    bill.setGeneratedAt(LocalDateTime.now());
	    bill.setDueDate(LocalDateTime.now().plusDays(5));
	    bill.setStatus(BillStatus.SENT);
	    bill.setTotalAmount(total);

	    billRepo.save(bill);

	    // ================= CREATE BILL ITEMS =================

	    List<bill_item_entity> items = new ArrayList<>();

	    // RENT
	    bill_item_entity rentItem = new bill_item_entity();
	    rentItem.setBill(bill);
	    rentItem.setType(BillItemType.RENT);
	    rentItem.setQuantity(1.0);
	    rentItem.setUnitPrice(rent);
	    rentItem.setAmount(rent);
	    rentItem.setDescription("Monthly Rent");
	    items.add(rentItem);

	    // MAINTENANCE
	    bill_item_entity maintenanceItem = new bill_item_entity();
	    maintenanceItem.setBill(bill);
	    maintenanceItem.setType(BillItemType.MAINTENANCE);
	    maintenanceItem.setQuantity(1.0);
	    maintenanceItem.setUnitPrice(maintenance);
	    maintenanceItem.setAmount(maintenance);
	    maintenanceItem.setDescription("Maintenance Charges");
	    items.add(maintenanceItem);

	    // ELECTRICITY (🔥 FULL BREAKDOWN)
	    bill_item_entity electricityItem = new bill_item_entity();
	    electricityItem.setBill(bill);
	    electricityItem.setType(BillItemType.ELECTRICITY);
	    electricityItem.setUnitsConsumed(units);
	    electricityItem.setQuantity(units);
	    electricityItem.setUnitPrice(rate);
	    electricityItem.setAmount(electricityAmount);
	    electricityItem.setDescription("Units: " + units + " × Rate: " + rate);
	    items.add(electricityItem);

	    itemRepo.saveAll(items);

	    // ================= CREATE PAYMENT (🔥 CRITICAL FIX) =================

	    payment_entity payment = new payment_entity();
	    payment.setBill(bill);
	    payment.setAmount(total);
	    payment.setPaymentStatus(PaymentStatus.PENDING);
	    payment.setPaymentMethod(null);
	    payment.setReference(null);
	    payment.setPaidAt(null);

	    paymentRepository.save(payment);

	    return "BILL_GENERATED";
	}

	// =============== Search Bills For Landlord ===============
	public List<tenant_bill_summary_dto> searchBillsForLandlord(
	        String landlordUsername,
	        bill_search_filter_dto filter
	) {

	    landlord_entity landlord = landlordRepository.findByUsername(landlordUsername).orElse(null);
	    if (landlord == null) return List.of();

	    // 🔥 MONTH VALIDATION
	    if (filter.getMonth() != null && !filter.getMonth().isBlank()) {
	        if (!filter.getMonth().matches("^\\d{4}-\\d{2}$")) {
	            throw new IllegalArgumentException("INVALID_MONTH_FORMAT");
	        }
	    }

	    // 🔥 SAFE ENUM
	    BillStatus billStatusEnum = null;
	    PaymentStatus paymentStatusEnum = null;

	    try {
	        if (filter.getBillStatus() != null && !filter.getBillStatus().isBlank()) {
	            billStatusEnum = BillStatus.valueOf(filter.getBillStatus().toUpperCase());
	        }
	    } catch (Exception e) {
	        throw new IllegalArgumentException("INVALID_BILL_STATUS");
	    }

	    try {
	        if (filter.getPaymentStatus() != null && !filter.getPaymentStatus().isBlank()) {
	            paymentStatusEnum = PaymentStatus.valueOf(filter.getPaymentStatus().toUpperCase());
	        }
	    } catch (Exception e) {
	        throw new IllegalArgumentException("INVALID_PAYMENT_STATUS");
	    }

	    BillStatus finalBillStatus = billStatusEnum;

	    Specification<bill_entity> spec = (root, query, cb) -> {

	        List<Predicate> predicates = new ArrayList<>();

	        predicates.add(cb.equal(root.get("tenant").get("landlord_code"),
	                landlord.getLandlord_code()));

	        if (filter.getTenantId() != null) {
	            predicates.add(cb.equal(root.get("tenant").get("id"), filter.getTenantId()));
	        }

	        if (filter.getBillId() != null) {
	            predicates.add(cb.equal(root.get("id"), filter.getBillId()));
	        }

	        if (filter.getMonth() != null && !filter.getMonth().isBlank()) {
	            predicates.add(cb.equal(root.get("billingMonth"), filter.getMonth()));
	        }

	        if (finalBillStatus != null) {
	            predicates.add(cb.equal(root.get("status"), finalBillStatus));
	        }

	        return cb.and(predicates.toArray(new Predicate[0]));
	    };

	    List<bill_entity> bills = billSearchFilterRepository.findAll(spec);

	    List<Long> billIds = bills.stream().map(b -> b.getId()).toList();

	    Map<Long, List<payment_entity>> paymentMap = paymentRepository
	            .findByBillIdIn(billIds)
	            .stream()
	            .collect(Collectors.groupingBy(p -> p.getBill().getId()));

	    PaymentStatus finalPaymentStatus = paymentStatusEnum;

	    return bills.stream()

	            .filter(bill -> {
	                if (finalPaymentStatus == null) return true;

	                return paymentMap.getOrDefault(bill.getId(), List.of())
	                        .stream()
	                        .anyMatch(p -> p.getPaymentStatus() == finalPaymentStatus);
	            })

	            .map(b -> {
	                tenant_bill_summary_dto dto = new tenant_bill_summary_dto();

	                dto.setBillId(b.getId());
	                dto.setMonth(b.getBillingMonth());
	                dto.setTotalAmount(b.getTotalAmount());
	                dto.setBillStatus(b.getStatus().name());
	                dto.setDueDate(b.getDueDate());

	                boolean paid = paymentMap.getOrDefault(b.getId(), List.of())
	                        .stream()
	                        .anyMatch(p -> p.getPaymentStatus() == PaymentStatus.SUCCESS);

	                dto.setPaymentStatus(paid ? "SUCCESS" : "PENDING");

	                return dto;
	            })
	            .toList();
	}

	// ===============================
	public tenants_without_bills_response_dto getTenantsWithoutBills(String landlordUsername, String month) {

		landlord_entity landlord = landlordRepository.findByUsername(landlordUsername).orElse(null);
		if (landlord == null)
			return new tenants_without_bills_response_dto();

		List<tenant_entity> tenants = tenantRepository.findAllByLandlordCode(landlord.getLandlord_code());

		//tenants who's bills are not activated
		List<tenant_entity> billingNotActivated = tenants.stream().filter(t -> t.getBilling_configured())
				.filter(t -> !t.getBilling_active()).toList();

		//tenants who's bills are not generated
		List<tenant_entity> billNotGenerated = tenants.stream().filter(t -> t.getBilling_configured())
				.filter(tenant_entity::getBilling_active)
				.filter(t -> billRepo.findByTenantAndBillingMonth(t, month).isEmpty()).toList();

		tenants_without_bills_response_dto dto = new tenants_without_bills_response_dto();
		dto.setBillingNotActivated(billingNotActivated);
		dto.setBillNotGenerated(billNotGenerated);

		return dto;
	}

	// ====================================
	@Scheduled(cron = "0 0 10 5 * ?")
	public void remindLandlordsToGenerateBills() {

		String month = YearMonth.now().toString();

		List<landlord_entity> landlords = landlordRepository.findAll();

		for (landlord_entity landlord : landlords) {

			List<tenant_entity> tenants = tenantRepository.findAllByLandlordCode(landlord.getLandlord_code());

			boolean pending = false;

			for (tenant_entity tenant : tenants) {

				if (!tenant.getBilling_configured())
					continue;

				boolean exists = billRepo.findByTenantAndBillingMonth(tenant, month).isPresent();

				if (!exists) {
					pending = true;
					break;
				}
			}

			if (pending) {

				SimpleMailMessage msg = new SimpleMailMessage();

				msg.setTo(landlord.getEmail());
				msg.setSubject("TMS - Generate Bills Reminder");

				msg.setText("Dear " + landlord.getFull_name() + ",\n\n" + "Some tenant bills for " + month
						+ " are not generated yet.\n\n" + "Please login and generate them.\n\n" + "Regards,\nTMS Team");

				mailSender.send(msg);
			}
		}
	}

	// =================================================
	@Scheduled(cron = "0 0 1 * * ?")
	@Transactional
	public void markOverdueBills() {

	    List<bill_entity> bills = billRepo.findAll();

	    for (bill_entity bill : bills) {
	        if (bill.getStatus() == BillStatus.SENT &&
	                bill.getDueDate().isBefore(LocalDateTime.now())) {

	            bill.setStatus(BillStatus.OVERDUE);
	        }
	    }

	    billRepo.saveAll(bills);
	}
	
	// ================================================
		private bill_item_entity createItem(bill_entity bill, BillItemType type, double amount) {
			bill_item_entity item = new bill_item_entity();
			item.setBill(bill);
			item.setType(type);
			item.setQuantity(1.0);
			item.setUnitPrice(amount);
			item.setAmount(amount);
			return item;
		}

//===========================================   Tenant Billing End Here  =====================================================

//  ===================== GET PENDING TENANT REQUESTS =====================
		public List<tenant_response_dto> getPendingTenantRequests(String landlordUsername) {

		    landlord_entity landlord = landlordRepository.findByUsername(landlordUsername).orElse(null);
		    if (landlord == null)
		        return null;

		    List<TenantRequestStatus> pendingLikeStatuses = List.of(
		        TenantRequestStatus.PENDING,
		        TenantRequestStatus.FIELDS_REJECTED,
		        TenantRequestStatus.TERMS_PENDING,
		        TenantRequestStatus.TERMS_PARTIALLY_ACCEPTED
		    );

		    List<tenant_entity> tenants =
		        tenantRepository.findByLandlordCodeAndStatusIn(
		            landlord.getLandlord_code(),
		            pendingLikeStatuses
		        );

		    return tenants.stream()
		            .map(tenant_response_dto::new)
		            .collect(Collectors.toList());
		}

//  ===================== GET APPROVED TENANTS =====================
	public List<tenant_response_dto> getApprovedTenants(String landlordUsername) {

		landlord_entity landlord = landlordRepository.findByUsername(landlordUsername).orElse(null);
		if (landlord == null)
			return null;

		List<tenant_entity> tenants = tenantRepository.findByLandlordCodeAndStatus(landlord.getLandlord_code(),
				TenantRequestStatus.APPROVED);
		return tenants.stream().map(tenant_response_dto::new).collect(Collectors.toList());
	}

//  ===================== GET VACATE REQUESTED TENANTS =====================
	public List<tenant_response_dto> getVacateRequestedTenants(String landlordUsername) {

		landlord_entity landlord = landlordRepository.findByUsername(landlordUsername).orElse(null);
		if (landlord == null)
			return null;

		List<tenant_entity> tenants = tenantRepository.findByLandlordCodeAndStatus(landlord.getLandlord_code(),
				TenantRequestStatus.VACATE_REQUESTED);
		return tenants.stream().map(tenant_response_dto::new).collect(Collectors.toList());
	}

// ===================== UPDATE TENANT DETAILS =====================
	@Transactional
	public String updateTenantDetails(String tenantUsername, String landlordUsername, landlord_tenant_update_dto dto) {

		landlord_entity landlord = landlordRepository.findByUsername(landlordUsername).orElse(null);
		if (landlord == null)
			return "LANDLORD_NOT_FOUND";

		tenant_entity tenant = tenantRepository.findByUsername(tenantUsername).orElse(null);
		if (tenant == null)
			return "TENANT_NOT_FOUND";
		if (tenant.getLandlord_code() == null || !tenant.getLandlord_code().equals(landlord.getLandlord_code()))
			return "UNAUTHORIZED";
		if (tenant.getRequest_status() != TenantRequestStatus.APPROVED)
			return "TENANT_NOT_APPROVED";

		if (dto.getCurrent_address() != null && !dto.getCurrent_address().isBlank())
			tenant.setCurrent_address(dto.getCurrent_address());
		if (dto.getLease_start_date() != null)
			tenant.setLease_start_date(dto.getLease_start_date());
		if (dto.getLease_end_date() != null)
			tenant.setLease_end_date(dto.getLease_end_date());
		if (dto.getMonthly_rent() != null)
			tenant.setMonthly_rent(dto.getMonthly_rent());

		tenantRepository.save(tenant);
		return "TENANT_DETAILS_UPDATED";
	}

    //===================== TERMINATE TENANT =====================
	private boolean hasPendingBills(tenant_entity tenant) {
	    return billRepo.existsByTenantAndStatusIn(
	        tenant,
	        List.of(
	            BillStatus.GENERATED,
	            BillStatus.SENT,
	            BillStatus.OVERDUE
	        )
	    );
	}
	@Transactional
	public String terminateTenant(String tenantUsername, String landlordUsername) {

		landlord_entity landlord = landlordRepository.findByUsername(landlordUsername).orElse(null);
		if (landlord == null)
			return "LANDLORD_NOT_FOUND";

		tenant_entity tenant = tenantRepository.findByUsername(tenantUsername).orElse(null);
		if (tenant == null)
			return "TENANT_NOT_FOUND";

		if (tenant.getLandlord_code() == null || !tenant.getLandlord_code().equals(landlord.getLandlord_code()))
			return "UNAUTHORIZED";

		if (tenant.getRequest_status() != TenantRequestStatus.APPROVED
				&& tenant.getRequest_status() != TenantRequestStatus.VACATE_REQUESTED)
			return "TENANT_NOT_ACTIVE";
		
		if (hasPendingBills(tenant)) {
	        return "PENDING_BILLS_EXIST";
	    }

		String tenantEmail = tenant.getEmail();
		String tenantUsernameStr = tenant.getUsername();
		Long tenantId = tenant.getId();

		// ================= 🔥 DELETE BILLING DATA =================

		List<bill_entity> bills = billRepo.findByTenant(tenant);

		if (bills != null && !bills.isEmpty()) {

			for (bill_entity bill : bills) {

				paymentRepository.deleteByBillId(bill.getId());
				itemRepo.deleteByBillId(bill.getId());
			}

			billRepo.deleteAll(bills);
		}

		// ================= 🔥 ELECTRICITY =================
		readingRepo.deleteByTenantId(tenantId);

		// ================= 🔥 LEASE =================
		leaseRepo.deleteByTenant(tenant);

		// ================= 🔥 RELATIONS =================

		identityRepository.deleteByTenantUsername(tenantUsername);

		tcResponsesRepository.deleteByTenantUsernameAndLandlordCode(tenant.getUsername(), tenant.getLandlord_code());

		// ================= 🔥 DELETE TENANT =================

		tenantRepository.delete(tenant);

		// ================= 🔥 EMAIL =================

		tenantService.sendTerminationEmail(tenantEmail, tenantUsernameStr, landlord.getFull_name());

		return "TENANT_TERMINATED";
	}

    //===================== CONFIRM VACATE REQUEST =====================
	@Transactional
	public String confirmVacateRequest(String tenantUsername, String landlordUsername) {

	    landlord_entity landlord = landlordRepository.findByUsername(landlordUsername).orElse(null);
	    if (landlord == null) return "LANDLORD_NOT_FOUND";

	    tenant_entity tenant = tenantRepository.findByUsername(tenantUsername).orElse(null);
	    if (tenant == null) return "TENANT_NOT_FOUND";

	    if (tenant.getLandlord_code() == null ||
	        !tenant.getLandlord_code().equals(landlord.getLandlord_code()))
	        return "UNAUTHORIZED";

	    if (tenant.getRequest_status() != TenantRequestStatus.VACATE_REQUESTED)
	        return "NO_VACATE_REQUEST";

	    // 🔥 BILL CHECK (MANDATORY)
	    if (hasPendingBills(tenant)) {
	        return "PENDING_BILLS_EXIST";
	    }

	    String tenantEmail = tenant.getEmail();
	    String tenantUsernameStr = tenant.getUsername();
	    Long tenantId = tenant.getId();

	    // ================= 🔥 DELETE BILLING DATA =================

	    List<bill_entity> bills = billRepo.findByTenant(tenant);

	    if (bills != null && !bills.isEmpty()) {

	        for (bill_entity bill : bills) {

	            paymentRepository.deleteByBillId(bill.getId());
	            itemRepo.deleteByBillId(bill.getId());
	        }

	        billRepo.deleteAll(bills);
	    }

	    // ================= 🔥 ELECTRICITY =================

	    readingRepo.deleteByTenantId(tenantId);

	    // ================= 🔥 LEASE =================

	    leaseRepo.deleteByTenant(tenant);

	    // ================= 🔥 RELATIONS =================

	    identityRepository.deleteByTenantUsername(tenantUsername);

	    tcResponsesRepository.deleteByTenantUsernameAndLandlordCode(
	            tenant.getUsername(),
	            tenant.getLandlord_code()
	    );

	    // ================= 🔥 DELETE TENANT =================

	    tenantRepository.delete(tenant);

	    // ================= 🔥 EMAIL =================

	    tenantService.sendVacateConfirmedEmail(
	            tenantEmail,
	            tenantUsernameStr,
	            landlord.getFull_name()
	    );

	    return "VACATE_CONFIRMED";
	}

	// ===================== REJECT TENANCY APPLICATION (pre-approval)
	// =====================
	@Transactional
	public String rejectApplication(String tenantUsername, String landlordUsername, List<String> rejectedFields) {

		landlord_entity landlord = landlordRepository.findByUsername(landlordUsername).orElse(null);
		if (landlord == null)
			return "LANDLORD_NOT_FOUND";

		tenant_entity tenant = tenantRepository.findByUsername(tenantUsername).orElse(null);
		if (tenant == null)
			return "TENANT_NOT_FOUND";

		if (tenant.getLandlord_code() == null || !tenant.getLandlord_code().equals(landlord.getLandlord_code()))
			return "UNAUTHORIZED";

		TenantRequestStatus status = tenant.getRequest_status();

		if (status == TenantRequestStatus.APPROVED || status == TenantRequestStatus.VACATE_REQUESTED
				|| status == TenantRequestStatus.APPLICATION_WITHDRAWN || status == TenantRequestStatus.FREE_TO_APPLY) {
			return "CANNOT_REJECT";
		}

		if (rejectedFields == null || rejectedFields.isEmpty())
			return "NO_FIELDS_SELECTED";

		// ✅ Build rejection reason
		StringBuilder reasons = new StringBuilder();

		for (String field : rejectedFields) {
			reasons.append("- ").append(getRejectionReason(field)).append("\n");
		}

		// ✅ Store rejected fields
		tenant.setRejected_fields(String.join(",", rejectedFields));
		tenant.setRejected_reasons(reasons.toString());
		tenant.setRejected_at(LocalDateTime.now());

		// ❗ DO NOT detach landlord here
		// tenant.setLandlord_code(null); ❌ remove this

		tenant.setRequest_status(TenantRequestStatus.FIELDS_REJECTED);

		tenantRepository.save(tenant);

		return "APPLICATION_REJECTED";
	}

	// ===================== WITHDRAW APPLICATION =====================
	@Transactional
	public String withdrawApplication(String username) {

		landlord_entity landlord = landlordRepository.findByUsername(username).orElse(null);
		if (landlord == null)
			return "LANDLORD_NOT_FOUND";

		// Only allow withdrawal when PENDING or ESCALATED
		if (landlord.getApproval_status() != LandlordApprovalStatus.PENDING
				&& landlord.getApproval_status() != LandlordApprovalStatus.ESCALATED) {
			return "CANNOT_WITHDRAW";
		}

		// Delete landlord_entity first
		landlordRepository.delete(landlord);

		// Delete user_entity
		user_entity user = userRepository.findByUsername(username).orElse(null);
		if (user != null) {
			userRepository.delete(user);
		}

		return "APPLICATION_WITHDRAWN";
	}

//  ===================== ESCALATE TO SUPER ADMIN =====================
	@Transactional
	public String escalateToSuperAdmin(String username, String reason) {

		landlord_entity landlord = landlordRepository.findByUsername(username).orElse(null);
		if (landlord == null)
			return "LANDLORD_NOT_FOUND";

		// Must be PENDING or ESCALATED
		if (landlord.getApproval_status() != LandlordApprovalStatus.PENDING
				&& landlord.getApproval_status() != LandlordApprovalStatus.ESCALATED)
			return "NOT_IN_PENDING_STATE";

		if (reason == null || reason.isBlank())
			return "MISSING_REASON";

		LocalDateTime now = LocalDateTime.now();

		// First time escalation — must wait 5 days from created_at
		if (landlord.getApproval_status() == LandlordApprovalStatus.PENDING) {
			long daysSinceCreation = ChronoUnit.DAYS.between(landlord.getCreated_at(), now);
			if (daysSinceCreation < 5) {
				long daysRemaining = 5 - daysSinceCreation;
				return "TOO_EARLY:" + daysRemaining;
			}
		}

		// Re-escalation — must wait 5 days from escalated_at
		if (landlord.getApproval_status() == LandlordApprovalStatus.ESCALATED) {
			long daysSinceEscalation = ChronoUnit.DAYS.between(landlord.getEscalated_at(), now);
			if (daysSinceEscalation < 5) {
				long daysRemaining = 5 - daysSinceEscalation;
				return "TOO_EARLY:" + daysRemaining;
			}
		}

		landlord.setApproval_status(LandlordApprovalStatus.ESCALATED);
		landlord.setEscalation_reason(reason);
		landlord.setEscalated_at(now);
		landlordRepository.save(landlord);

		// Notify all super admins via email
		sendEscalationNotificationToSuperAdmin(landlord.getUsername(), landlord.getFull_name(), reason);

		return "ESCALATED_SUCCESS";
	}

//=============================================== HELPER METHODS =============================================================
	private String generateOtp() {
		Random random = new Random();
		int otp = 100000 + random.nextInt(900000);
		return String.valueOf(otp);
	}

	private String getRejectionReason(String field) {
		return switch (field.trim()) {
		case "full_name" -> "Full Name appears to be invalid or incomplete.";
		case "phone_number" -> "Phone Number is invalid or incorrect.";
		case "aadhar_number" -> "Aadhaar Number is invalid or incorrect.";
		case "pan_number" -> "PAN Card Number is invalid or incorrect.";
		case "permanent_address" -> "Permanent Address is incomplete or invalid.";
		case "permanent_city" -> "City name is invalid or incomplete.";
		case "permanent_state" -> "State name is invalid or incomplete.";
		case "permanent_pincode" -> "Pincode is invalid or incorrect.";
		default -> "Field is invalid or incorrect.";
		};
	}

	private void sendOtpEmail(String toEmail, String otp) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setTo(toEmail);
		message.setSubject("TMS - Landlord Registration OTP");
		message.setText("Dear User,\n\nYour OTP for landlord registration is: " + otp
				+ "\n\nThis OTP is valid for 5 minutes only." + "\n\nDo not share this OTP with anyone."
				+ "\n\nRegards,\nTMS Team");
		mailSender.send(message);
	}

	private void sendApprovalEmail(String toEmail, String username, String landlordCode) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setTo(toEmail);
		message.setSubject("TMS - Landlord Application Approved!");
		message.setText("Dear " + username + ",\n\nCongratulations! Your landlord application has been approved."
				+ "\n\nYour Landlord Code is: " + landlordCode + "\n\nYou can now login to the TMS platform."
				+ "\n\nRegards,\nTMS Team");
		mailSender.send(message);
	}

	private void sendRejectionEmail(String toEmail, String username, String reason, List<String> rejectedFields) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setTo(toEmail);
		message.setSubject("TMS - Landlord Application Rejected");
		message.setText("Dear " + username + ",\n\nUnfortunately your landlord application has been rejected."
				+ "\n\nReason: " + reason + "\n\nThe following fields need to be corrected: "
				+ String.join(", ", rejectedFields) + "\n\nYou have 3 days to re-apply with updated details."
				+ "\n\nIf you do not re-apply within 3 days, your account will be removed." + "\n\nRegards,\nTMS Team");
		mailSender.send(message);
	}

	private void sendApplicationRejectedEmail(String toEmail, String tenantUsername, String tenantFullName,
			String landlordName, String reason) {
		SimpleMailMessage msg = new SimpleMailMessage();
		msg.setTo(toEmail);
		msg.setSubject("TMS - Tenancy Application Rejected");
		msg.setText("Dear " + tenantFullName + ",\n\nYour tenancy application to landlord " + landlordName
				+ " has been rejected." + "\n\nReason: " + reason
				+ "\n\nYou are free to apply to another landlord from your dashboard." + "\n\nRegards,\nTMS Team");
		mailSender.send(msg);
	}

	// ===================== EMAIL HELPER =====================
	private void sendEscalationNotificationToSuperAdmin(String landlordUsername, String landlordFullName,
			String reason) {
		// Fetch all super admins and notify them
		List<com.example.new_tenant_management_system.Entity.super_admin_entity> superAdmins = superAdminRepository
				.findAll();

		for (com.example.new_tenant_management_system.Entity.super_admin_entity superAdmin : superAdmins) {
			SimpleMailMessage msg = new SimpleMailMessage();
			msg.setTo(superAdmin.getEmail());
			msg.setSubject("TMS - Landlord Application Escalated");
			msg.setText("Dear Super Admin,\n\nLandlord " + landlordFullName + " (username: " + landlordUsername
					+ ") has escalated their application" + " due to no admin action." + "\n\nReason: " + reason
					+ "\n\nPlease login to your dashboard to review and take action." + "\n\nRegards,\nTMS Team");
			mailSender.send(msg);
		}
	}

	private void sendBillGeneratedEmailToTenant(String toEmail, String tenantName, String month, Double amount,
			String dueDate) {

		SimpleMailMessage msg = new SimpleMailMessage();

		msg.setTo(toEmail);
		msg.setSubject("TMS - New Rent Bill Generated");

		msg.setText("Dear " + tenantName + ",\n\n" + "Your rent bill for " + month + " has been generated.\n\n"
				+ "Total Amount: ₹" + amount + "\n" + "Due Date: " + dueDate + "\n\n"
				+ "Please pay before due date.\n\n" + "Regards,\nTMS Team");

		mailSender.send(msg);
	}
}