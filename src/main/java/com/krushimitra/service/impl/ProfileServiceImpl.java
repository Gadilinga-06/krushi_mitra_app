package com.krushimitra.service.impl;

import java.math.BigDecimal;
import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.krushimitra.constants.AppConstants;
import com.krushimitra.constants.ApprovalStatus;
import com.krushimitra.dto.AdvisorProfileDto;
import com.krushimitra.dto.AdvisorProfileUpdateRequest;
import com.krushimitra.dto.ChangePasswordRequest;
import com.krushimitra.dto.FarmerProfileDto;
import com.krushimitra.dto.FarmerProfileUpdateRequest;
import com.krushimitra.entity.AdvisorProfile;
import com.krushimitra.entity.FarmerProfile;
import com.krushimitra.entity.User;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.AdvisorProfileRepository;
import com.krushimitra.repository.FarmerProfileRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AuditLogService;
import com.krushimitra.service.ProfileService;
import com.krushimitra.utils.PhoneNumberUtils;

@Service
public class ProfileServiceImpl implements ProfileService {

	private static final String STRONG_PASSWORD_PATTERN =
			"^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&#^()_+=-]).{8,72}$";

	private final UserRepository userRepository;
	private final FarmerProfileRepository farmerProfileRepository;
	private final AdvisorProfileRepository advisorProfileRepository;
	private final TenantIsolationGuard tenantIsolationGuard;
	private final PasswordEncoder passwordEncoder;
	private final AuditLogService auditLogService;

	public ProfileServiceImpl(
			UserRepository userRepository,
			FarmerProfileRepository farmerProfileRepository,
			AdvisorProfileRepository advisorProfileRepository,
			TenantIsolationGuard tenantIsolationGuard,
			PasswordEncoder passwordEncoder,
			AuditLogService auditLogService) {
		this.userRepository = userRepository;
		this.farmerProfileRepository = farmerProfileRepository;
		this.advisorProfileRepository = advisorProfileRepository;
		this.tenantIsolationGuard = tenantIsolationGuard;
		this.passwordEncoder = passwordEncoder;
		this.auditLogService = auditLogService;
	}

	@Override
	@Transactional(readOnly = true)
	public FarmerProfileDto getFarmerProfile(Long farmerId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		User user = requireTenantUser(farmerId, tenantId, "Farmer");
		FarmerProfile profile = farmerProfileRepository.findByUserIdAndTenantId(farmerId, tenantId)
				.orElseGet(() -> defaultFarmerProfile(user, tenantId));
		return toFarmerDto(user, profile);
	}

	@Override
	@Transactional
	public FarmerProfileDto updateFarmerProfile(Long farmerId, FarmerProfileUpdateRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		User user = requireTenantUser(farmerId, tenantId, "Farmer");

		String normalizedEmail = normalizeOptionalEmail(request.getEmail());
		String currentEmail = user.getEmail() != null ? user.getEmail().trim().toLowerCase(Locale.ROOT) : null;
		if (normalizedEmail != null && !normalizedEmail.equalsIgnoreCase(currentEmail)) {
			if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
				throw new BusinessValidationException("An account with this email already exists.");
			}
			user.setEmailVerified(false);
		}
		user.setEmail(normalizedEmail);
		user.setFullName(request.getFullName().trim());
		user.setPreferredLanguage(normalizeLanguage(request.getPreferredLanguage(), user.getPreferredLanguage()));
		userRepository.save(user);

		FarmerProfile profile = farmerProfileRepository.findByUserIdAndTenantId(farmerId, tenantId)
				.orElseGet(() -> defaultFarmerProfile(user, tenantId));
		profile.setVillage(trimOrNull(request.getVillage()));
		profile.setTaluk(trimOrNull(request.getTaluk()));
		profile.setDistrict(request.getDistrict().trim());
		profile.setState(request.getState().trim());
		profile.setPincode(trimOrNull(request.getPincode()));
		profile.setTotalLandAcres(request.getTotalLandAcres() != null ? request.getTotalLandAcres() : BigDecimal.ZERO);
		profile.setLandholdingCategory(trimOrNull(request.getLandholdingCategory()));
		profile.setOwnershipStatus(trimOrNull(request.getOwnershipStatus()));
		profile.setPrimaryFarmingActivity(trimOrNull(request.getPrimaryFarmingActivity()));
		profile.setPrimaryCrops(trimOrNull(request.getPrimaryCrops()));
		profile.setSocialCategory(trimOrNull(request.getSocialCategory()));
		profile.setAnnualIncomeRange(trimOrNull(request.getAnnualIncomeRange()));
		profile.setFarmingExperienceYears(
				request.getFarmingExperienceYears() != null ? request.getFarmingExperienceYears() : 0);
		profile.setPrimarySoilType(trimOrNull(request.getPrimarySoilType()));
		profile.setIrrigationAccess(request.isIrrigationAccess());
		profile.setIrrigationAvailableExplicit(request.isIrrigationAccess());
		profile.setHasBankAccount(request.getHasBankAccount());
		profile.setHasAadhaar(request.getHasAadhaar());
		profile.setHasFruitsId(request.getHasFruitsId());
		farmerProfileRepository.save(profile);

		auditLogService.log(
				tenantId,
				farmerId,
				"ROLE_FARMER",
				"FARMER_PROFILE_UPDATED",
				"FARMER_PROFILE",
				String.valueOf(farmerId),
				null,
				"Updated farmer profile details"
		);
		return toFarmerDto(user, profile);
	}

	@Override
	@Transactional(readOnly = true)
	public AdvisorProfileDto getAdvisorProfile(Long advisorId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		User user = requireTenantUser(advisorId, tenantId, "Advisor");
		AdvisorProfile profile = advisorProfileRepository.findByUserIdAndTenantId(advisorId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Advisor profile not found."));
		return toAdvisorDto(user, profile);
	}

	@Override
	@Transactional
	public AdvisorProfileDto updateAdvisorProfile(Long advisorId, AdvisorProfileUpdateRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		User user = requireTenantUser(advisorId, tenantId, "Advisor");
		AdvisorProfile profile = advisorProfileRepository.findByUserIdAndTenantId(advisorId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Advisor profile not found."));

		String normalizedMobile = null;
		if (StringUtils.hasText(request.getMobileNumber())) {
			normalizedMobile = PhoneNumberUtils.normalizeIndianMobile(request.getMobileNumber());
			if (!normalizedMobile.equals(user.getMobileNumber())
					&& userRepository.existsByMobileNumber(normalizedMobile)) {
				throw new BusinessValidationException("An account with this mobile number already exists.");
			}
		}

		user.setFullName(request.getFullName().trim());
		user.setMobileNumber(normalizedMobile);
		user.setPreferredLanguage(normalizeLanguage(request.getPreferredLanguage(), user.getPreferredLanguage()));
		userRepository.save(user);

		profile.setQualification(request.getQualification().trim());
		profile.setSpecialization(request.getSpecialization().trim());
		profile.setExperienceYears(Math.max(0, request.getExperienceYears()));
		profile.setRegistrationNumber(trimOrNull(request.getRegistrationNumber()));
		profile.setDistrict(trimOrNull(request.getDistrict()));
		profile.setState(request.getState().trim());
		profile.setLanguagesSpoken(
				StringUtils.hasText(request.getLanguagesSpoken()) ? request.getLanguagesSpoken().trim() : "Kannada,English");
		profile.setBio(trimOrNull(request.getBio()));
		profile.setAvailableForConsultation(request.isAvailableForConsultation());
		profile.setAvailabilityNote(trimOrNull(request.getAvailabilityNote()));
		advisorProfileRepository.save(profile);

		auditLogService.log(
				tenantId,
				advisorId,
				"ROLE_ADVISOR",
				"ADVISOR_PROFILE_UPDATED",
				"ADVISOR_PROFILE",
				String.valueOf(profile.getId()),
				null,
				"Updated advisor profile details"
		);
		return toAdvisorDto(user, profile);
	}

	@Override
	@Transactional
	public void changePassword(Long userId, String actorRole, ChangePasswordRequest request) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		User user = requireTenantUser(userId, tenantId, "User");

		if (!StringUtils.hasText(user.getPasswordHash())
				|| !passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
			throw new BusinessValidationException("Current password is incorrect.");
		}
		if (!request.getNewPassword().equals(request.getConfirmNewPassword())) {
			throw new BusinessValidationException("New password and confirmation password do not match.");
		}
		if (!request.getNewPassword().matches(STRONG_PASSWORD_PATTERN)) {
			throw new BusinessValidationException(
					"Password must be 8-72 characters with uppercase, lowercase, number, and special character.");
		}
		if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
			throw new BusinessValidationException("New password must be different from your current password.");
		}

		user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
		userRepository.save(user);

		auditLogService.log(
				tenantId,
				userId,
				actorRole,
				"PASSWORD_CHANGED",
				"USER",
				String.valueOf(userId),
				null,
				"Self-service password change completed"
		);
	}

	private User requireTenantUser(Long userId, Long tenantId, String label) {
		return userRepository.findByIdAndTenantId(userId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException(label + " account not found."));
	}

	private FarmerProfile defaultFarmerProfile(User user, Long tenantId) {
		FarmerProfile profile = new FarmerProfile();
		profile.setTenantId(tenantId);
		profile.setUser(user);
		profile.setState("Karnataka");
		profile.setTotalLandAcres(BigDecimal.ZERO);
		profile.setFarmingExperienceYears(0);
		return profile;
	}

	private FarmerProfileDto toFarmerDto(User user, FarmerProfile profile) {
		return new FarmerProfileDto(
				user.getId(),
				user.getFullName(),
				user.getMobileNumber(),
				user.getEmail(),
				user.getPreferredLanguage(),
				profile.getVillage(),
				profile.getTaluk(),
				profile.getDistrict(),
				profile.getState(),
				profile.getPincode(),
				profile.getTotalLandAcres(),
				profile.getLandholdingCategory(),
				profile.getOwnershipStatus(),
				profile.getPrimaryFarmingActivity(),
				profile.getPrimaryCrops(),
				profile.getSocialCategory(),
				profile.getAnnualIncomeRange(),
				profile.getFarmingExperienceYears(),
				profile.getPrimarySoilType(),
				profile.isIrrigationAccess(),
				profile.getHasBankAccount(),
				profile.getHasAadhaar(),
				profile.getHasFruitsId(),
				profile.isKycVerified()
		);
	}

	private AdvisorProfileDto toAdvisorDto(User user, AdvisorProfile profile) {
		return new AdvisorProfileDto(
				user.getId(),
				user.getFullName(),
				user.getEmail(),
				user.getMobileNumber(),
				user.getPreferredLanguage(),
				profile.getQualification(),
				profile.getSpecialization(),
				profile.getExperienceYears(),
				profile.getRegistrationNumber(),
				profile.getDistrict(),
				profile.getState(),
				profile.getLanguagesSpoken(),
				profile.getBio(),
				profile.getApprovalStatus() != null ? profile.getApprovalStatus() : ApprovalStatus.PENDING,
				profile.isAvailableForConsultation(),
				profile.getAvailabilityNote()
		);
	}

	private String normalizeOptionalEmail(String email) {
		if (!StringUtils.hasText(email)) {
			return null;
		}
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private String normalizeLanguage(String candidate, String fallback) {
		if (!StringUtils.hasText(candidate)) {
			return StringUtils.hasText(fallback) ? fallback : AppConstants.DEFAULT_LANGUAGE;
		}
		String code = candidate.trim().toLowerCase(Locale.ROOT);
		return switch (code) {
			case "en", "kn", "hi", "te", "ta" -> code;
			default -> StringUtils.hasText(fallback) ? fallback : AppConstants.DEFAULT_LANGUAGE;
		};
	}

	private String trimOrNull(String val) {
		return StringUtils.hasText(val) ? val.trim() : null;
	}
}
