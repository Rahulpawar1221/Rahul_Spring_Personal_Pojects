package com.example.new_tenant_management_system.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import jakarta.persistence.criteria.Predicate;

import com.example.new_tenant_management_system.Dto.bill_item_dto;
import com.example.new_tenant_management_system.Dto.bill_search_filter_dto;
import com.example.new_tenant_management_system.Dto.tenant_bill_details_dto;
import com.example.new_tenant_management_system.Dto.tenant_bill_summary_dto;
import com.example.new_tenant_management_system.Dto.tenant_pay_bill_dto;
import com.example.new_tenant_management_system.Dto.tenant_profile_dto;
import com.example.new_tenant_management_system.Dto.tenant_request_dto;
import com.example.new_tenant_management_system.Dto.tenant_tc_response_item_dto;
import com.example.new_tenant_management_system.Dto.tenant_tc_submit_response_dto;
import com.example.new_tenant_management_system.Dto.tenant_track_dto;
import com.example.new_tenant_management_system.Dto.tenant_update_profile_dto;
import com.example.new_tenant_management_system.Entity.Roles;
import com.example.new_tenant_management_system.Entity.TenantRequestStatus;
import com.example.new_tenant_management_system.Entity.TermStatus;
import com.example.new_tenant_management_system.Entity.bill_entity;
import com.example.new_tenant_management_system.Entity.landlord_entity;
import com.example.new_tenant_management_system.Entity.lease_agreement_entity;
import com.example.new_tenant_management_system.Entity.payment_entity;
import com.example.new_tenant_management_system.Entity.tenant_entity;
import com.example.new_tenant_management_system.Entity.tenant_landlord_identity_link;
import com.example.new_tenant_management_system.Entity.tenant_tc_responses;
import com.example.new_tenant_management_system.Entity.user_entity;
import com.example.new_tenant_management_system.Enums.BillStatus;
import com.example.new_tenant_management_system.Enums.PaymentStatus;
import com.example.new_tenant_management_system.Enums.TermType;
import com.example.new_tenant_management_system.Repository.bill_repository;
import com.example.new_tenant_management_system.Repository.bill_search_filter_repository;
import com.example.new_tenant_management_system.Repository.landlord_repository;
import com.example.new_tenant_management_system.Repository.lease_agreement_repository;
import com.example.new_tenant_management_system.Repository.payment_repository;
import com.example.new_tenant_management_system.Repository.tenant_landlord_identity_link_repository;
import com.example.new_tenant_management_system.Repository.tenant_repository;
import com.example.new_tenant_management_system.Repository.tenant_tc_responses_repository;
import com.example.new_tenant_management_system.Repository.user_repository;

import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class tenant_service {

	@Autowired
	private tenant_repository tenantRepository;

	@Autowired
	private user_repository userRepository;

	@Autowired
	private landlord_repository landlordRepository;

	@Autowired
	private tenant_tc_responses_repository tcResponsesRepository;

	@Autowired
	private JavaMailSender mailSender;

	@Autowired
	private tenant_landlord_identity_link_repository identityRepository;

	@Autowired
	private lease_agreement_repository leaseRepo;

	@Autowired
	private bill_repository billRepository;

	@Autowired
	private payment_repository paymentRepository;

	@Autowired
	private bill_search_filter_repository billSearchFilterRepository;

// ===================== HARDCODED REJECTION REASONS =====================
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

//====================================== REGISTER TO LANDLORD STARTS HERE =====================================================
	@Transactional
	public String registerToLandlord(String username, tenant_request_dto dto) {

	    // ================= USER VALIDATION =================
	    user_entity user = userRepository.findByUsername(username).orElse(null);
	    if (user == null) return "USER_NOT_FOUND";

	    if (user.getRole() != Roles.TENANT) return "NOT_A_TENANT";

	    // ================= LANDLORD VALIDATION =================
	    landlord_entity landlord = landlordRepository
	            .findByLandlordCode(dto.getLandlord_code())
	            .orElse(null);

	    if (landlord == null) return "INVALID_LANDLORD_CODE";

	    // ================= FIELD VALIDATIONS =================
	    if (dto.getFull_name() == null || dto.getFull_name().isBlank()) return "MISSING_FULL_NAME";
	    if (dto.getPhone_number() == null || dto.getPhone_number().isBlank()) return "MISSING_PHONE_NUMBER";
	    if (!dto.getPhone_number().matches("^[6-9]\\d{9}$")) return "INVALID_PHONE_NUMBER";
	    if (dto.getAadhar_number() == null || dto.getAadhar_number().isBlank()) return "MISSING_AADHAR_NUMBER";
	    if (dto.getPan_number() == null || dto.getPan_number().isBlank()) return "MISSING_PAN_NUMBER";
	    if (dto.getPermanent_address() == null || dto.getPermanent_address().isBlank()) return "MISSING_PERMANENT_ADDRESS";
	    if (dto.getPermanent_city() == null || dto.getPermanent_city().isBlank()) return "MISSING_PERMANENT_CITY";
	    if (dto.getPermanent_state() == null || dto.getPermanent_state().isBlank()) return "MISSING_PERMANENT_STATE";
	    if (dto.getPermanent_pincode() == null || dto.getPermanent_pincode().isBlank()) return "MISSING_PERMANENT_PINCODE";

	    // ================= FETCH OR CREATE TENANT =================
	    tenant_entity tenant = tenantRepository.findByUsername(username).orElse(null);

	    boolean isNewTenant = false;

	    if (tenant == null) {
	        tenant = new tenant_entity();
	        tenant.setUser(user);
	        tenant.setUsername(user.getUsername());
	        tenant.setEmail(user.getEmail());
	        tenant.setRole(Roles.TENANT);
	        isNewTenant = true;
	    }

	    // ================= ACTIVE REQUEST CHECK =================
	    if (!isNewTenant) {
	        if (tenant.getRequest_status() == TenantRequestStatus.PENDING)
	            return "REQUEST_ALREADY_PENDING";

	        if (tenant.getRequest_status() == TenantRequestStatus.TERMS_PENDING
	                || tenant.getRequest_status() == TenantRequestStatus.TERMS_PARTIALLY_ACCEPTED)
	            return "TERMS_ALREADY_PENDING";

	        if (tenant.getRequest_status() == TenantRequestStatus.APPROVED)
	            return "ALREADY_APPROVED";
	    }

	    // ================= 🔥 IDENTITY CONSISTENCY CHECK =================
	    if (tenant.getAadhar_number() != null &&
	            !tenant.getAadhar_number().equals(dto.getAadhar_number())) {
	        return "AADHAR_MISMATCH_WITH_PROFILE";
	    }

	    if (tenant.getPan_number() != null &&
	            !tenant.getPan_number().equals(dto.getPan_number())) {
	        return "PAN_MISMATCH_WITH_PROFILE";
	    }

	    // ================= GLOBAL IDENTITY CHECK =================
	    if (isNewTenant) {
	        if (identityRepository.findByAadharNumber(dto.getAadhar_number()).isPresent()
	                || identityRepository.findByPanNumber(dto.getPan_number()).isPresent()) {
	            return "IDENTITY_ALREADY_LINKED";
	        }
	    }

	    // ================= SET / UPDATE DATA =================
	    tenant.setFull_name(dto.getFull_name());
	    tenant.setPhone_number(dto.getPhone_number());
	    tenant.setAadhar_number(dto.getAadhar_number());
	    tenant.setPan_number(dto.getPan_number());

	    tenant.setPermanent_address(dto.getPermanent_address());
	    tenant.setPermanent_city(dto.getPermanent_city());
	    tenant.setPermanent_state(dto.getPermanent_state());
	    tenant.setPermanent_pincode(dto.getPermanent_pincode());

	    tenant.setLandlord_code(dto.getLandlord_code());

	    tenant.setRequest_status(TenantRequestStatus.PENDING);
	    tenant.setRequested_at(LocalDateTime.now());

	    // RESET STATE
	    tenant.setRejected_fields(null);
	    tenant.setRejected_reasons(null);
	    tenant.setRejected_at(null);
	    tenant.setCancelled_at(null);
	    tenant.setTerms_conditions_snapshot(null);
	    tenant.setTc_response_deadline(null);

	    if (isNewTenant) {
	        tenant.setReapply_count(0);
	        tenant.setTc_resend_count(0);
	    }

	    // ================= SAVE =================
	    tenantRepository.save(tenant);

	    // ================= EMAIL =================
	    sendRequestSubmittedEmail(user.getEmail(), user.getUsername(), landlord.getFull_name());

	    return "REQUEST_SUBMITTED";
	}

	// ===================== TRACK REQUEST =====================
	public tenant_track_dto trackRequest(String username) {

		tenant_entity tenant = tenantRepository.findByUsername(username).orElse(null);
		if (tenant == null)
			return null;
		if (tenant.getRequest_status() == TenantRequestStatus.TERMS_PENDING
				|| tenant.getRequest_status() == TenantRequestStatus.TERMS_PARTIALLY_ACCEPTED) {
			List<tenant_tc_responses> tcTerms = tcResponsesRepository.findAllByTenantAndLandlord(username,
					tenant.getLandlord_code());
			return new tenant_track_dto(tenant, tcTerms);
		}
		return new tenant_track_dto(tenant);
	}

// ===================== RE-APPLY AFTER FIELDS_REJECTED =====================
	@Transactional
	public String reApply(String username, tenant_request_dto dto) {

		tenant_entity tenant = tenantRepository.findByUsername(username).orElse(null);

		if (tenant == null)
			return "TENANT_NOT_FOUND";

		if (tenant.getLandlord_code() == null)
			return "NO_ACTIVE_LANDLORD";

		if (tenant.getRequest_status() == TenantRequestStatus.PENDING)
			return "ALREADY_PENDING_REVIEW";

		if (tenant.getRequest_status() != TenantRequestStatus.FIELDS_REJECTED)
			return "NOT_FIELDS_REJECTED";

		if (tenant.getRejected_fields() == null || tenant.getRejected_fields().isBlank())
			return "NO_REJECTED_FIELDS_FOUND";

		// 🔥 COUNT LOGIC
		int count = tenant.getReapply_count() == null ? 0 : tenant.getReapply_count();

		if (count >= 3) {

			// ✅ STORE BEFORE NULLING (IMPORTANT FIX)
			String landlordCode = tenant.getLandlord_code();

			// 🔥 CLEANUP (SAFE ORDER)
			identityRepository.deleteByTenantUsername(tenant.getUsername());

			tcResponsesRepository.deleteByTenantUsernameAndLandlordCode(tenant.getUsername(), landlordCode);

			// 🔥 NO HARD DELETE (FIXED)
			tenant.setRequest_status(TenantRequestStatus.FREE_TO_APPLY);
			tenant.setLandlord_code(null);
			tenant.setCancelled_at(LocalDateTime.now());

			tenant.setRejected_fields(null);
			tenant.setRejected_reasons(null);
			tenant.setRejected_at(null);

			tenantRepository.save(tenant);

			return "REAPPLY_LIMIT_EXCEEDED";
		}

		int remaining = 3 - count;

		List<String> rejectedFields = List.of(tenant.getRejected_fields().split(","));

		for (String field : rejectedFields) {

			switch (field.trim()) {

			case "full_name" -> {
				if (dto.getFull_name() == null || dto.getFull_name().isBlank())
					return "MISSING_FULL_NAME";
				tenant.setFull_name(dto.getFull_name());
			}

			case "phone_number" -> {
				if (dto.getPhone_number() == null || dto.getPhone_number().isBlank())
					return "MISSING_PHONE_NUMBER";
				if (!dto.getPhone_number().matches("^[6-9]\\d{9}$"))
					return "INVALID_PHONE_NUMBER";
				tenant.setPhone_number(dto.getPhone_number());
			}

			case "aadhar_number" -> {
				if (dto.getAadhar_number() == null || dto.getAadhar_number().isBlank())
					return "MISSING_AADHAR_NUMBER";
				if (!dto.getAadhar_number().matches("^\\d{12}$"))
					return "INVALID_AADHAR";
				tenant.setAadhar_number(dto.getAadhar_number());
			}

			case "pan_number" -> {
				if (dto.getPan_number() == null || dto.getPan_number().isBlank())
					return "MISSING_PAN_NUMBER";
				if (!dto.getPan_number().matches("^[A-Z]{5}[0-9]{4}[A-Z]$"))
					return "INVALID_PAN";
				tenant.setPan_number(dto.getPan_number());
			}

			case "permanent_address" -> {
				if (dto.getPermanent_address() == null || dto.getPermanent_address().isBlank())
					return "MISSING_PERMANENT_ADDRESS";
				tenant.setPermanent_address(dto.getPermanent_address());
			}

			case "permanent_city" -> {
				if (dto.getPermanent_city() == null || dto.getPermanent_city().isBlank())
					return "MISSING_PERMANENT_CITY";
				tenant.setPermanent_city(dto.getPermanent_city());
			}

			case "permanent_state" -> {
				if (dto.getPermanent_state() == null || dto.getPermanent_state().isBlank())
					return "MISSING_PERMANENT_STATE";
				tenant.setPermanent_state(dto.getPermanent_state());
			}

			case "permanent_pincode" -> {
				if (dto.getPermanent_pincode() == null || dto.getPermanent_pincode().isBlank())
					return "MISSING_PERMANENT_PINCODE";
				tenant.setPermanent_pincode(dto.getPermanent_pincode());
			}

			default -> {
				return "INVALID_REJECTED_FIELD";
			}
			}
		}

		tenant.setReapply_count(count + 1);

		tenant.setRequest_status(TenantRequestStatus.PENDING);
		tenant.setRequested_at(LocalDateTime.now());
		tenant.setRejected_fields(null);
		tenant.setRejected_reasons(null);
		tenant.setRejected_at(null);

		tenantRepository.save(tenant);

		return "REAPPLIED_SUCCESS_" + remaining;
	}

	// ===================== RESPOND TO T&C =====================
	@Transactional
	public String respondToTc(String username, tenant_tc_submit_response_dto dto) {

		tenant_entity tenant = tenantRepository.findByUsername(username).orElse(null);
		if (tenant == null)
			return "TENANT_NOT_FOUND";

		if (tenant.getRequest_status() == TenantRequestStatus.APPROVED)
			return "ALREADY_COMPLETED";

		if (tenant.getRequest_status() != TenantRequestStatus.TERMS_PENDING
				&& tenant.getRequest_status() != TenantRequestStatus.TERMS_PARTIALLY_ACCEPTED)
			return "NO_TERMS_PENDING";

		if (dto.getResponses() == null || dto.getResponses().isEmpty())
			return "MISSING_RESPONSES";

		List<tenant_tc_responses> allTerms = tcResponsesRepository.findAllByTenantAndLandlord(username,
				tenant.getLandlord_code());

		if (allTerms.isEmpty())
			return "NO_TERMS_FOUND";

		if (dto.getResponses().size() != allTerms.size())
			return "INCOMPLETE_RESPONSES";

		Map<Integer, tenant_tc_responses> termMap = new HashMap<>();
		for (tenant_tc_responses term : allTerms) {
			termMap.put(term.getTerm_number(), term);
		}

		for (tenant_tc_response_item_dto response : dto.getResponses()) {

			tenant_tc_responses term = termMap.get(response.getTerm_number());
			if (term == null)
				return "INVALID_TERM_NUMBER";

			if (term.getTerm_status() == TermStatus.ACCEPTED)
				continue;

			term.setTerm_status(response.isAccepted() ? TermStatus.ACCEPTED : TermStatus.REJECTED);
			term.setResponded_at(LocalDateTime.now());

			tcResponsesRepository.save(term);
		}

		long notAccepted = tcResponsesRepository.countNotAcceptedTermsByLandlordCode(username,
				tenant.getLandlord_code(), TermStatus.ACCEPTED);

		landlord_entity landlord = landlordRepository.findByLandlordCode(tenant.getLandlord_code()).orElse(null);

		String landlordName = (landlord != null) ? landlord.getFull_name() : "your landlord";

		if (notAccepted == 0) {

			if (identityRepository.findByAadharNumber(tenant.getAadhar_number()).isPresent()
					|| identityRepository.findByPanNumber(tenant.getPan_number()).isPresent()) {
				return "IDENTITY_ALREADY_LINKED";
			}

			List<tenant_tc_responses> finalTerms = tcResponsesRepository.findAllByTenantAndLandlord(username,
					tenant.getLandlord_code());

			// ================= 🔥 SPLIT TERMS =================

			List<tenant_tc_responses> billingTerms = finalTerms.stream()
					.filter(t -> t.getTerm_type() == TermType.BILLING).toList();

			List<tenant_tc_responses> tncTerms = finalTerms.stream().filter(t -> t.getTerm_type() == TermType.TNC)
					.toList();

			// ================= 🔥 BUILD STRUCTURED SNAPSHOT =================

			Map<String, Double> billingMap = new HashMap<>();
			List<String> allowedKeys = List.of("RENT", "DEPOSIT", "MAINTENANCE", "ELECTRICITY");

			for (tenant_tc_responses term : billingTerms) {

				if (term.getTerm_value() == null)
					continue;

				String key = term.getTerm_text();

				if (!allowedKeys.contains(key)) {
					return "INVALID_BILLING_TERMS";
				}

				billingMap.put(key, term.getTerm_value());
			}

			if (!billingMap.containsKey("RENT") || !billingMap.containsKey("ELECTRICITY")) {
				return "INVALID_BILLING_TERMS";
			}

			// 🔥 JSON SNAPSHOT (REPLACEMENT DONE HERE)
			try {
				com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();

				tenant.setBilling_details_snapshot(mapper.writeValueAsString(billingMap));

				tenant.setTerms_conditions_snapshot(
						mapper.writeValueAsString(tncTerms.stream().map(tenant_tc_responses::getTerm_text).toList()));

			} catch (Exception e) {
				return "SNAPSHOT_ERROR";
			}

			// ================= LEASE AGREEMENT =================

			lease_agreement_entity agreement = leaseRepo.findByTenant(tenant).orElse(new lease_agreement_entity());

			agreement.setTenant(tenant);
			agreement.setRent_amount(billingMap.getOrDefault("RENT", 0.0));
			agreement.setDeposit_amount(billingMap.getOrDefault("DEPOSIT", 0.0));
			agreement.setMaintenance_amount(billingMap.getOrDefault("MAINTENANCE", 0.0));
			agreement.setElectricity_rate(billingMap.getOrDefault("ELECTRICITY", 0.0));

			if (agreement.getCreated_at() == null) {
				agreement.setCreated_at(LocalDateTime.now());
			}

			leaseRepo.save(agreement);

			// ================= TENANT FLAGS =================

			tenant.setBilling_configured(true);
			tenant.setBilling_active(false);
			tenant.setRequest_status(TenantRequestStatus.APPROVED);
			tenant.setApproved_at(LocalDateTime.now());

			tenant.setTc_resend_count(0);
			tenant.setReapply_count(0);
			tenant.setTc_response_deadline(null);

			tenantRepository.save(tenant);

			// ================= IDENTITY =================

			tenant_landlord_identity_link identity = new tenant_landlord_identity_link();
			identity.setTenant(tenant);
			identity.setUsername(tenant.getUsername());
			identity.setEmail(tenant.getEmail());
			identity.setAadharNumber(tenant.getAadhar_number());
			identity.setPanNumber(tenant.getPan_number());
			identity.setLandlord_code(tenant.getLandlord_code());
			identity.setLinked_at(LocalDateTime.now());

			identityRepository.save(identity);

			tcResponsesRepository.deleteByTenantUsernameAndLandlordCode(username, tenant.getLandlord_code());

			sendApprovalEmail(tenant.getEmail(), tenant.getUsername(), landlordName);

			return "ALL_ACCEPTED_APPROVED";
		}

		tenant.setRequest_status(TenantRequestStatus.TERMS_PARTIALLY_ACCEPTED);
		tenantRepository.save(tenant);

		return "SOME_REJECTED_LANDLORD_NOTIFIED";
	}

//======================================= Register to landlord ends here ======================================================

//========================================= Tenant Billing Start =============================================================

	public List<tenant_bill_summary_dto> searchBillsForTenant(
	        String username,
	        bill_search_filter_dto filter
	) {

	    tenant_entity tenant = tenantRepository.findByUsername(username).orElse(null);
	    if (tenant == null) return List.of();

	    // 🔥 MONTH VALIDATION
	    if (filter.getMonth() != null && !filter.getMonth().isBlank()) {
	        if (!filter.getMonth().matches("^\\d{4}-\\d{2}$")) {
	            throw new IllegalArgumentException("INVALID_MONTH_FORMAT");
	        }
	    }

	    // 🔥 SAFE ENUM PARSING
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

	        predicates.add(cb.equal(root.get("tenant"), tenant));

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

	// ======================================
	public tenant_bill_details_dto getBillDetails(String username, Long billId) {

		tenant_entity tenant = tenantRepository.findByUsername(username).orElse(null);
		if (tenant == null)
			return null;

		bill_entity bill = billRepository.findById(billId).orElse(null);
		if (bill == null)
			return null;

		if (!bill.getTenant().getId().equals(tenant.getId()))
			return null;

		tenant_bill_details_dto dto = new tenant_bill_details_dto();
		dto.setBillId(bill.getId());
		dto.setMonth(bill.getBillingMonth());
		dto.setTotalAmount(bill.getTotalAmount());
		dto.setStatus(bill.getStatus().name());
		dto.setDueDate(bill.getDueDate());

		List<bill_item_dto> items = bill.getItems() == null ? List.of() : bill.getItems().stream().map(i -> {
			bill_item_dto item = new bill_item_dto();
			item.setType(i.getType().name());
			item.setDescription(i.getDescription());
			item.setQuantity(i.getQuantity());
			item.setUnitPrice(i.getUnitPrice());
			item.setAmount(i.getAmount());
			item.setUnitsConsumed(i.getUnitsConsumed());
			return item;
		}).toList();

		dto.setItems(items);

		return dto;
	}

	// ===================
	@Transactional
	public Map<String, Object> payBill(String username, tenant_pay_bill_dto dto) {

	    tenant_entity tenant = tenantRepository.findByUsername(username).orElse(null);
	    if (tenant == null) throw new IllegalArgumentException("TENANT_NOT_FOUND");

	    bill_entity bill = billRepository.findById(dto.getBillId()).orElse(null);
	    if (bill == null) throw new IllegalArgumentException("BILL_NOT_FOUND");

	    if (!bill.getTenant().getId().equals(tenant.getId()))
	        throw new IllegalArgumentException("UNAUTHORIZED");

	    if (bill.getStatus() == BillStatus.PAID)
	        throw new IllegalArgumentException("ALREADY_PAID");

	    if (bill.getStatus() != BillStatus.SENT && bill.getStatus() != BillStatus.OVERDUE)
	        throw new IllegalArgumentException("INVALID_BILL_STATE");

	    // ================= PAYMENT FETCH =================

	    payment_entity payment = paymentRepository.findByBill(bill)
	            .stream()
	            .findFirst()
	            .orElse(null);

	    if (payment == null)
	        throw new IllegalArgumentException("PAYMENT_NOT_INITIALIZED");

	    // ================= UPDATE PAYMENT =================

	    payment.setPaymentMethod(dto.getPaymentMethod());
	    payment.setPaymentStatus(PaymentStatus.SUCCESS);
	    payment.setReference(
	            dto.getReference() != null && !dto.getReference().isBlank()
	                    ? dto.getReference()
	                    : UUID.randomUUID().toString()
	    );
	    payment.setPaidAt(LocalDateTime.now());

	    paymentRepository.save(payment);

	    // ================= UPDATE BILL =================

	    bill.setStatus(BillStatus.PAID);
	    billRepository.save(bill);

	    // ================= 🔥 FETCH UNPAID BILLS (DB FILTERED) =================

	    List<bill_entity> unpaidBills =
	            billRepository.findByTenantAndStatusInOrderByGeneratedAtDesc(
	                    tenant,
	                    List.of(BillStatus.SENT, BillStatus.OVERDUE)
	            );

	    List<tenant_bill_summary_dto> pendingDtos = unpaidBills.stream().map(b -> {
	        tenant_bill_summary_dto dtoRes = new tenant_bill_summary_dto();
	        dtoRes.setBillId(b.getId());
	        dtoRes.setMonth(b.getBillingMonth());
	        dtoRes.setTotalAmount(b.getTotalAmount());
	        dtoRes.setBillStatus(b.getStatus().name());
	        dtoRes.setDueDate(b.getDueDate());
	        dtoRes.setPaymentStatus("PENDING");
	        return dtoRes;
	    }).toList();

	    Map<String, Object> response = new HashMap<>();
	    response.put("message", "PAYMENT_SUCCESS");
	    response.put("remainingUnpaidBills", pendingDtos);

	    return response;
	}

	// =============
	public List<payment_entity> getPaymentHistory(String username) {

		tenant_entity tenant = tenantRepository.findByUsername(username).orElse(null);
		if (tenant == null)
			return List.of();

		List<bill_entity> bills = billRepository.findByTenantOrderByGeneratedAtDesc(tenant);

		List<Long> billIds = bills.stream().map(b -> b.getId()).toList();

		if (billIds.isEmpty())
			return List.of();

		return paymentRepository.findByBillIn(bills);
	}

//=========================================  Tenant Billing Ends  ============================================================
	// ===================== WITHDRAW APPLICATION (unified) =====================
	@Transactional
	public String withdrawApplication(String username) {

		tenant_entity tenant = tenantRepository.findByUsername(username).orElse(null);
		if (tenant == null)
			return "TENANT_NOT_FOUND";

		TenantRequestStatus status = tenant.getRequest_status();

		// Only allow withdrawal during pre-approval stages
		if (status == TenantRequestStatus.APPROVED || status == TenantRequestStatus.VACATE_REQUESTED
				|| status == TenantRequestStatus.ESCALATED || status == TenantRequestStatus.APPLICATION_WITHDRAWN
				|| status == TenantRequestStatus.FREE_TO_APPLY) {
			return "CANNOT_WITHDRAW";
		}

		// Notify landlord if there was an active landlord connection
		String landlordCode = tenant.getLandlord_code();
		if (landlordCode != null) {
			landlord_entity landlord = landlordRepository.findByLandlordCode(landlordCode).orElse(null);
			if (landlord != null) {
				sendWithdrawalNotificationToLandlord(landlord.getEmail(), landlord.getFull_name(), tenant.getUsername(),
						tenant.getFull_name());
			}
		}

		// Clear TC responses and landlord fields — keep personal data
//        tcResponsesRepository.deleteByTenantUsernameAndLandlordCode(username,tenant.getLandlord_code());
//        tenant.setLandlord_code(null);
//        tenant.setRejected_fields(null);
//        tenant.setRejected_reasons(null);
//        tenant.setRejected_at(null);
//        tenant.setTerms_conditions_snapshot(null);
//        tenant.setTc_response_deadline(null);
		clearTenantLandlordFields(tenant);

		tenant.setRequest_status(TenantRequestStatus.APPLICATION_WITHDRAWN);
		tenant.setCancelled_at(LocalDateTime.now());
		tenantRepository.save(tenant);

		return "APPLICATION_WITHDRAWN";
	}

// ===================== RAISE VACATE REQUEST =====================
	private boolean hasPendingBills(tenant_entity tenant) {
	    return billRepository.existsByTenantAndStatusIn(
	        tenant,
	        List.of(
	            BillStatus.GENERATED,
	            BillStatus.SENT,
	            BillStatus.OVERDUE
	        )
	    );
	}
	
	@Transactional
	public String raiseVacateRequest(String username) {

	    tenant_entity tenant = tenantRepository.findByUsername(username).orElse(null);
	    if (tenant == null) return "TENANT_NOT_FOUND";

	    if (tenant.getRequest_status() != TenantRequestStatus.APPROVED)
	        return "NOT_APPROVED";

	    if (tenant.getVacate_requested_at() != null)
	        return "VACATE_ALREADY_REQUESTED";

	    // 🔥 BILL CHECK
	    if (hasPendingBills(tenant)) {
	        return "PENDING_BILLS_EXIST";
	    }

	    tenant.setRequest_status(TenantRequestStatus.VACATE_REQUESTED);
	    tenant.setVacate_requested_at(LocalDateTime.now());

	    tenantRepository.save(tenant);

	    landlord_entity landlord = landlordRepository
	            .findByLandlordCode(tenant.getLandlord_code())
	            .orElse(null);

	    if (landlord != null) {
	        sendVacateRequestToLandlordEmail(
	                landlord.getEmail(),
	                landlord.getFull_name(),
	                tenant.getUsername(),
	                tenant.getFull_name()
	        );
	    }

	    return "VACATE_REQUEST_RAISED";
	}

// ===================== WITHDRAW VACATE REQUEST =====================
	@Transactional
	public String withdrawVacateRequest(String username) {

		tenant_entity tenant = tenantRepository.findByUsername(username).orElse(null);
		if (tenant == null)
			return "TENANT_NOT_FOUND";
		if (tenant.getRequest_status() != TenantRequestStatus.VACATE_REQUESTED)
			return "NO_VACATE_REQUEST";

		tenant.setRequest_status(TenantRequestStatus.APPROVED);
		tenant.setVacate_requested_at(null);
		tenantRepository.save(tenant);

		landlord_entity landlord = landlordRepository.findByLandlordCode(tenant.getLandlord_code()).orElse(null);
		if (landlord != null) {
			sendVacateWithdrawnToLandlordEmail(landlord.getEmail(), landlord.getFull_name(), tenant.getUsername(),
					tenant.getFull_name());
		}

		return "VACATE_REQUEST_WITHDRAWN";
	}

	// ===================== ESCALATE TO ADMIN =====================
	@Transactional
	public String escalateToAdmin(String username, String reason) {

		tenant_entity tenant = tenantRepository.findByUsername(username).orElse(null);
		if (tenant == null)
			return "TENANT_NOT_FOUND";

		// Must be in VACATE_REQUESTED or ESCALATED status
		if (tenant.getRequest_status() != TenantRequestStatus.VACATE_REQUESTED
				&& tenant.getRequest_status() != TenantRequestStatus.ESCALATED)
			return "NOT_IN_VACATE_REQUESTED";

		if (reason == null || reason.isBlank())
			return "MISSING_REASON";

		LocalDateTime now = LocalDateTime.now();

		// First time escalation — must wait 5 days from vacate_requested_at
		if (tenant.getRequest_status() == TenantRequestStatus.VACATE_REQUESTED) {
			long daysSinceVacate = ChronoUnit.DAYS.between(tenant.getVacate_requested_at(), now);
			if (daysSinceVacate < 5) {
				long daysRemaining = 5 - daysSinceVacate;
				return "TOO_EARLY:" + daysRemaining;
			}
		}

		// Re-escalation — must wait 5 days from escalated_at
		if (tenant.getRequest_status() == TenantRequestStatus.ESCALATED) {
			long daysSinceEscalation = ChronoUnit.DAYS.between(tenant.getEscalated_at(), now);
			if (daysSinceEscalation < 5) {
				long daysRemaining = 5 - daysSinceEscalation;
				return "TOO_EARLY:" + daysRemaining;
			}
		}

		tenant.setRequest_status(TenantRequestStatus.ESCALATED);
		tenant.setEscalation_reason(reason);
		tenant.setEscalated_at(now);
		tenantRepository.save(tenant);

		return "ESCALATED_SUCCESS";
	}

	// ===================== GET TENANT PROFILE =====================
	public tenant_profile_dto getProfile(String username) {

		user_entity user = userRepository.findByUsername(username).orElse(null);
		if (user == null)
			return null;

		tenant_entity tenant = tenantRepository.findByUsername(username).orElse(null);

		// If tenant_entity doesn't exist yet — return only username and email
		if (tenant == null) {
			return new tenant_profile_dto(user);
		}

		return new tenant_profile_dto(user, tenant);
	}

// =========================== Check if Sensitive fields are allowed to update ==============================
	private boolean isSensitiveEditable(TenantRequestStatus status) {
		return status == TenantRequestStatus.PENDING || status == TenantRequestStatus.FIELDS_REJECTED
				|| status == TenantRequestStatus.APPLICATION_WITHDRAWN || status == TenantRequestStatus.FREE_TO_APPLY;
	}

// ===================== UPDATE TENANT PROFILE =====================
	@Transactional
	public String updateProfile(String username, tenant_update_profile_dto dto) {

		tenant_entity tenant = tenantRepository.findByUsername(username).orElse(null);
		if (tenant == null)
			return "PROFILE_NOT_FOUND";

		user_entity user = userRepository.findByUsername(username).orElse(null);
		if (user == null)
			return "USER_NOT_FOUND";

		// Only update fields that are provided — keep rest intact
		if (dto.getFull_name() != null && !dto.getFull_name().isBlank())
			tenant.setFull_name(dto.getFull_name());
		if (dto.getPhone_number() != null && !dto.getPhone_number().isBlank()) {
			if (!dto.getPhone_number().matches("^[6-9]\\d{9}$"))
				return "INVALID_PHONE_NUMBER";
			tenant.setPhone_number(dto.getPhone_number());
		}
		// Aadhaar update
		if (dto.getAadhar_number() != null && !dto.getAadhar_number().isBlank()) {
			if (!isSensitiveEditable(tenant.getRequest_status())) {
				return "CANNOT_UPDATE_AADHAR_AFTER_APPROVAL";
			}
			tenant.setAadhar_number(dto.getAadhar_number());
		}
		// PAN
		if (dto.getPan_number() != null && !dto.getPan_number().isBlank()) {
			if (!isSensitiveEditable(tenant.getRequest_status())) {
				return "CANNOT_UPDATE_PAN_AFTER_APPROVAL";
			}
			tenant.setPan_number(dto.getPan_number());
		}
		if (dto.getPermanent_address() != null && !dto.getPermanent_address().isBlank())
			tenant.setPermanent_address(dto.getPermanent_address());
		if (dto.getPermanent_city() != null && !dto.getPermanent_city().isBlank())
			tenant.setPermanent_city(dto.getPermanent_city());
		if (dto.getPermanent_state() != null && !dto.getPermanent_state().isBlank())
			tenant.setPermanent_state(dto.getPermanent_state());
		if (dto.getPermanent_pincode() != null && !dto.getPermanent_pincode().isBlank())
			tenant.setPermanent_pincode(dto.getPermanent_pincode());

		tenant.setUser(user); // ensure relation stays consistent
		userRepository.save(user);
		tenantRepository.save(tenant);
		return "PROFILE_UPDATED";
	}
// =============================== Update Email Workflow Starts Here =================================================

	// ==================== Request Email Update =====================

	@Transactional
	public String requestEmailUpdate(String username, String newEmail) {

		tenant_entity tenant = tenantRepository.findByUsername(username).orElse(null);
		if (tenant == null)
			return "TENANT_NOT_FOUND";

		user_entity user = userRepository.findByUsername(username).orElse(null);
		if (user == null)
			return "USER_NOT_FOUND";

		newEmail = newEmail.trim().toLowerCase();

		Optional<user_entity> existingUser = userRepository.findByEmail(newEmail);
		if (existingUser.isPresent() && !existingUser.get().getUsername().equals(username)) {
			return "EMAIL_ALREADY_EXISTS";
		}

		LocalDateTime now = LocalDateTime.now();

		// ✅ STEP 1: RESET BLOCK IF EXPIRED (PLACE HERE)
		if (tenant.getEmail_update_blocked_until() != null && tenant.getEmail_update_blocked_until().isBefore(now)) {

			tenant.setEmail_update_blocked_until(null);
			tenant.setEmail_update_otp_count(0);
		}

		// 🔴 STEP 2: BLOCK CHECK
		if (tenant.getEmail_update_blocked_until() != null && tenant.getEmail_update_blocked_until().isAfter(now)) {
			return "OTP_BLOCKED_TRY_AFTER_3_DAYS";
		}

		// 🔴 OTP STILL VALID
		if (tenant.getEmail_update_otp_expiry() != null && tenant.getEmail_update_otp_expiry().isAfter(now)) {
			return "OTP_ALREADY_SENT_CHECK_EMAIL";
		}

		// 🔴 COUNTER INIT
		Integer count = tenant.getEmail_update_otp_count();
		if (count == null)
			count = 0;

		if (count >= 3) {
			tenant.setEmail_update_blocked_until(now.plusDays(3));
			tenant.setEmail_update_otp_count(0);
			tenantRepository.save(tenant);
			return "OTP_LIMIT_EXCEEDED_BLOCKED";
		}

		// 🔥 GENERATE OTP
		String otp = generateEmailUpdateOtp();

		tenant.setEmail_update_otp(otp); // (optional: hash)
		tenant.setEmail_update_otp_expiry(now.plusMinutes(3));
		tenant.setPending_email(newEmail);
		tenant.setEmail_update_otp_count(count + 1);

		tenantRepository.save(tenant);

		sendEmailUpdateOtp(newEmail, otp);

		return "OTP_SENT";
	}

	// ============== Send OTP Email =========================
	private void sendEmailUpdateOtp(String toEmail, String otp) {
		SimpleMailMessage msg = new SimpleMailMessage();
		msg.setTo(toEmail);
		msg.setSubject("TMS - Email Update OTP");
		msg.setText("Your OTP for updating email is: " + otp + "\n\nThis OTP is valid for 3 minutes.");
		mailSender.send(msg);
	}

	// =============== Verify the send OTP ==================
	@Transactional
	public String verifyEmailUpdateOtp(String username, String otp) {

		tenant_entity tenant = tenantRepository.findByUsername(username).orElse(null);
		if (tenant == null)
			return "TENANT_NOT_FOUND";

		user_entity user = userRepository.findByUsername(username).orElse(null);
		if (user == null)
			return "USER_NOT_FOUND";

		LocalDateTime now = LocalDateTime.now();

		if (tenant.getEmail_update_otp() == null)
			return "NO_OTP_FOUND";

		if (tenant.getEmail_update_otp_expiry() == null || tenant.getEmail_update_otp_expiry().isBefore(now)) {
			return "OTP_EXPIRED";
		}

		if (!tenant.getEmail_update_otp().equals(otp))
			return "INVALID_OTP";

		// ✅ UPDATE EMAIL
		String newEmail = tenant.getPending_email();

		user.setEmail(newEmail);
		tenant.setEmail(newEmail);

		// ✅ CLEAR OTP DATA
		tenant.setEmail_update_otp(null);
		tenant.setEmail_update_otp_expiry(null);
		tenant.setPending_email(null);
		tenant.setEmail_update_otp_count(0);

		userRepository.save(user);
		tenantRepository.save(tenant);

		return "EMAIL_UPDATED_SUCCESS";
	}
// ============================== Update Email Workflow Ends Here   =================================================

// ===================== HELPER — Clear Tenant Landlord Fields =====================
	public void clearTenantLandlordFields(tenant_entity tenant) {

		String landlordCode = tenant.getLandlord_code();

		if (landlordCode != null) {
			tcResponsesRepository.deleteByTenantUsernameAndLandlordCode(tenant.getUsername(), landlordCode);
		}

		tenant.setLandlord_code(null);

	    // 🔴 CRITICAL FIX (your missing part)
	    tenant.setRejected_fields(null);
	    tenant.setRejected_reasons(null);
	    tenant.setRejected_at(null);

	    tenant.setTerms_conditions_snapshot(null);
	    tenant.setTc_response_deadline(null);

	    tenant.setApproved_at(null);
	    tenant.setApproved_by(null);

	    tenant.setEscalated_at(null);
	    tenant.setEscalation_reason(null);

	    tenant.setLease_start_date(null);
	    tenant.setLease_end_date(null);
	    tenant.setMonthly_rent(null);

	    tenant.setBilling_configured(false);
	    tenant.setBilling_active(false);

		// ❌ REMOVED status mutation here
	}

//================================================ ALL HELPER METHOS FROM HERE ===============================================

//  =================================  SCHEDULERS ====================================
	@Scheduled(fixedRate = 3600000)
	@Transactional
	public void autoCancelExpiredRequests() {
		LocalDateTime cutoff = LocalDateTime.now().minusDays(1);
		LocalDateTime now = LocalDateTime.now();
		tenantRepository.autoCancelExpiredPendingRequests(cutoff, now);
		tenantRepository.autoCancelExpiredTcRequests(now);

		List<tenant_entity> tenants = tenantRepository.findByRequestStatus(TenantRequestStatus.FREE_TO_APPLY);
		for (tenant_entity t : tenants) {
			if (t.getLandlord_code() != null && t.getTc_response_deadline() == null) {
				tcResponsesRepository.deleteByTenantUsernameAndLandlordCode(t.getUsername(), t.getLandlord_code());
			}
		}
	}

//  =================================  OTP Generator Methods  ===============================

	private String generateEmailUpdateOtp() {
		int otp = (int) (Math.random() * 900000) + 100000;
		return String.valueOf(otp);
	}

	private Double extractNumericValue(String text) {
		if (text == null)
			return 0.0;

		String numeric = text.replaceAll("[^0-9.]", "");
		if (numeric.isEmpty())
			return 0.0;

		return Double.parseDouble(numeric);
	}

//  ====================================  EMAIL HELPERS  =======================================
	private void sendRequestSubmittedEmail(String toEmail, String tenantUsername, String landlordName) {
		SimpleMailMessage msg = new SimpleMailMessage();
		msg.setTo(toEmail);
		msg.setSubject("TMS - Landlord Request Submitted");
		msg.setText("Dear " + tenantUsername + ",\n\nYour request to join landlord " + landlordName
				+ " has been submitted successfully."
				+ "\n\nYou will be notified once the landlord reviews your request."
				+ "\n\nYou can track your request status from your dashboard." + "\n\nRegards,\nTMS Team");
		mailSender.send(msg);
	}

	public void sendApprovalEmail(String toEmail, String tenantUsername, String landlordName) {
		SimpleMailMessage msg = new SimpleMailMessage();
		msg.setTo(toEmail);
		msg.setSubject("TMS - You are now officially a Tenant!");
		msg.setText("Dear " + tenantUsername + ",\n\nCongratulations! You have been successfully linked to landlord "
				+ landlordName + "." + "\n\nYou can now view your full tenancy details from your dashboard."
				+ "\n\nRegards,\nTMS Team");
		mailSender.send(msg);
	}

	public void sendFieldsRejectedEmail(String toEmail, String tenantUsername, String landlordName,
			String rejectedReasons) {
		SimpleMailMessage msg = new SimpleMailMessage();
		msg.setTo(toEmail);
		msg.setSubject("TMS - Landlord Request - Action Required");
		msg.setText("Dear " + tenantUsername + ",\n\nYour request to join landlord " + landlordName
				+ " requires corrections." + "\n\nThe following issues were found:\n" + rejectedReasons
				+ "\n\nPlease login and re-submit the corrected fields from your dashboard."
				+ "\n\nRegards,\nTMS Team");
		mailSender.send(msg);
	}

	public void sendTcEmail(String toEmail, String tenantUsername, String landlordName,
			List<tenant_tc_responses> terms) {
		StringBuilder termsList = new StringBuilder();
		for (tenant_tc_responses term : terms) {
			termsList.append(term.getTerm_number()).append(". ").append(term.getTerm_text()).append(" [")
					.append(term.getTerm_status()).append("]").append("\n");
		}

		SimpleMailMessage msg = new SimpleMailMessage();
		msg.setTo(toEmail);
		msg.setSubject("TMS - Terms & Conditions Sent by Landlord");
		msg.setText("Dear " + tenantUsername + ",\n\nLandlord " + landlordName
				+ " has sent you the Terms & Conditions for your tenancy." + "\n\nTerms & Conditions:\n" + termsList
				+ "\n\nPlease login to your dashboard to respond to each term individually."
				+ "\n\nNote: You have 3 days to respond." + "\n\nRegards,\nTMS Team");
		mailSender.send(msg);
	}

	private void sendPartialTcRejectionToLandlord(String toEmail, String landlordName, String tenantUsername,
			String tenantFullName, List<tenant_tc_responses> terms) {
		StringBuilder termsList = new StringBuilder();
		for (tenant_tc_responses term : terms) {
			termsList.append(term.getTerm_number()).append(". ").append(term.getTerm_text()).append(" [")
					.append(term.getTerm_status()).append("]").append("\n");
		}

		SimpleMailMessage msg = new SimpleMailMessage();
		msg.setTo(toEmail);
		msg.setSubject("TMS - Tenant Partially Accepted T&C");
		msg.setText("Dear " + landlordName + ",\n\nTenant " + tenantFullName + " (username: " + tenantUsername
				+ ") has responded to your Terms & Conditions." + "\n\nCurrent status of each term:\n" + termsList
				+ "\n\nPlease login to your dashboard to resend corrected terms for the rejected ones."
				+ "\n\nRegards,\nTMS Team");
		mailSender.send(msg);
	}

	private void sendTenantApprovedNotificationToLandlord(String toEmail, String landlordName, String tenantUsername,
			String tenantFullName) {
		SimpleMailMessage msg = new SimpleMailMessage();
		msg.setTo(toEmail);
		msg.setSubject("TMS - Tenant Fully Onboarded!");
		msg.setText("Dear " + landlordName + ",\n\nTenant " + tenantFullName + " (username: " + tenantUsername
				+ ") has accepted all Terms & Conditions" + " and is now officially linked to your property."
				+ "\n\nRegards,\nTMS Team");
		mailSender.send(msg);
	}

	public void sendTerminationEmail(String toEmail, String tenantUsername, String landlordName) {
		SimpleMailMessage msg = new SimpleMailMessage();
		msg.setTo(toEmail);
		msg.setSubject("TMS - Tenancy Terminated by Landlord");
		msg.setText("Dear " + tenantUsername + ",\n\nYour tenancy under landlord " + landlordName
				+ " has been terminated by the landlord."
				+ "\n\nYou are now free to apply to another landlord from your dashboard." + "\n\nRegards,\nTMS Team");
		mailSender.send(msg);
	}

	private void sendVacateRequestToLandlordEmail(String toEmail, String landlordName, String tenantUsername,
			String tenantFullName) {
		SimpleMailMessage msg = new SimpleMailMessage();
		msg.setTo(toEmail);
		msg.setSubject("TMS - Tenant Vacate Request Received");
		msg.setText("Dear " + landlordName + ",\n\nTenant " + tenantFullName + " (username: " + tenantUsername
				+ ") has raised a vacate request."
				+ "\n\nAs per the terms and conditions, the tenant has given 1 month notice."
				+ "\n\nPlease login to your dashboard to confirm the vacate request." + "\n\nRegards,\nTMS Team");
		mailSender.send(msg);
	}

	private void sendVacateWithdrawnToLandlordEmail(String toEmail, String landlordName, String tenantUsername,
			String tenantFullName) {
		SimpleMailMessage msg = new SimpleMailMessage();
		msg.setTo(toEmail);
		msg.setSubject("TMS - Tenant Vacate Request Withdrawn");
		msg.setText("Dear " + landlordName + ",\n\nTenant " + tenantFullName + " (username: " + tenantUsername
				+ ") has withdrawn their vacate request." + "\n\nThe tenancy continues as normal."
				+ "\n\nRegards,\nTMS Team");
		mailSender.send(msg);
	}

	public void sendVacateConfirmedEmail(String toEmail, String tenantUsername, String landlordName) {
		SimpleMailMessage msg = new SimpleMailMessage();
		msg.setTo(toEmail);
		msg.setSubject("TMS - Vacate Request Confirmed");
		msg.setText("Dear " + tenantUsername + ",\n\nYour vacate request has been confirmed by landlord " + landlordName
				+ "." + "\n\nYour tenancy has ended. You are free to apply to another landlord."
				+ "\n\nRegards,\nTMS Team");
		mailSender.send(msg);
	}

	private void sendWithdrawalNotificationToLandlord(String toEmail, String landlordName, String tenantUsername,
			String tenantFullName) {
		SimpleMailMessage msg = new SimpleMailMessage();
		msg.setTo(toEmail);
		msg.setSubject("TMS - Tenant Withdrew Application");
		msg.setText("Dear " + landlordName + ",\n\nTenant " + tenantFullName + " (username: " + tenantUsername
				+ ") has withdrawn their tenancy application." + "\n\nNo further action is required from your side."
				+ "\n\nRegards,\nTMS Team");
		mailSender.send(msg);
	}

	public void sendForcedDetachmentEmailToTenant(String toEmail, String tenantUsername, String landlordName,
			String adminUsername) {
		SimpleMailMessage msg = new SimpleMailMessage();
		msg.setTo(toEmail);
		msg.setSubject("TMS - Tenancy Detached by Admin");
		msg.setText("Dear " + tenantUsername + ",\n\nYour tenancy under landlord " + landlordName
				+ " has been forcefully detached by admin " + adminUsername + "."
				+ "\n\nYou are now free to apply to another landlord from your dashboard." + "\n\nRegards,\nTMS Team");
		mailSender.send(msg);
	}

	public void sendForcedDetachmentEmailToLandlord(String toEmail, String landlordName, String tenantUsername,
			String tenantFullName, String adminUsername) {
		SimpleMailMessage msg = new SimpleMailMessage();
		msg.setTo(toEmail);
		msg.setSubject("TMS - Tenant Forcefully Detached by Admin");
		msg.setText("Dear " + landlordName + ",\n\nTenant " + tenantFullName + " (username: " + tenantUsername
				+ ") has been forcefully detached from your property" + " by admin " + adminUsername
				+ " due to an unresolved vacate request."
				+ "\n\nIf you have any concerns please contact the support team." + "\n\nRegards,\nTMS Team");
		mailSender.send(msg);
	}

	private void sendPaymentSuccessEmailToTenant(String toEmail, String tenantName, Double amount) {

		SimpleMailMessage msg = new SimpleMailMessage();

		msg.setTo(toEmail);
		msg.setSubject("TMS - Payment Successful");

		msg.setText("Dear " + tenantName + ",\n\n" + "Your payment of ₹" + amount
				+ " has been received successfully.\n\n" + "Thank you.\n\n" + "Regards,\nTMS Team");

		mailSender.send(msg);
	}

	private void sendPaymentReceivedEmailToLandlord(String toEmail, String landlordName, String tenantName,
			Double amount) {

		SimpleMailMessage msg = new SimpleMailMessage();

		msg.setTo(toEmail);
		msg.setSubject("TMS - Tenant Payment Received");

		msg.setText("Dear " + landlordName + ",\n\n" + "Tenant " + tenantName + " has paid ₹" + amount + ".\n\n"
				+ "Regards,\nTMS Team");

		mailSender.send(msg);
	}
}
