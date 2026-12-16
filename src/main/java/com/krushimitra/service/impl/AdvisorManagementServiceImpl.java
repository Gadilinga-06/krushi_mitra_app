package com.krushimitra.service.impl;

import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.krushimitra.constants.ApprovalStatus;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.dto.AdvisorApprovalDto;
import com.krushimitra.entity.AdvisorProfile;
import com.krushimitra.entity.User;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.integration.EmailGateway;
import com.krushimitra.mapper.AdvisorMapper;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.AdvisorProfileRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AdvisorManagementService;
import com.krushimitra.service.AuditLogService;

@Service
public class AdvisorManagementServiceImpl implements AdvisorManagementService {

	private final AdvisorProfileRepository advisorProfileRepository;
	private final TenantIsolationGuard tenantIsolationGuard;
	private final AdvisorMapper advisorMapper;
	private final AuditLogService auditLogService;
	private final EmailGateway emailGateway;
	private final UserRepository userRepository;

	public AdvisorManagementServiceImpl(
			AdvisorProfileRepository advisorProfileRepository,
			TenantIsolationGuard tenantIsolationGuard,
			AdvisorMapper advisorMapper,
			AuditLogService auditLogService,
			EmailGateway emailGateway) {
		this(advisorProfileRepository, tenantIsolationGuard, advisorMapper, auditLogService, emailGateway, null);
	}

	@Autowired
	public AdvisorManagementServiceImpl(
			AdvisorProfileRepository advisorProfileRepository,
			TenantIsolationGuard tenantIsolationGuard,
			AdvisorMapper advisorMapper,
			AuditLogService auditLogService,
			EmailGateway emailGateway,
			UserRepository userRepository) {
		this.advisorProfileRepository = advisorProfileRepository;
		this.tenantIsolationGuard = tenantIsolationGuard;
		this.advisorMapper = advisorMapper;
		this.auditLogService = auditLogService;
		this.emailGateway = emailGateway;
		this.userRepository = userRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public List<AdvisorApprovalDto> getPendingAdvisors() {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		return advisorProfileRepository
				.findAllByTenantIdAndApprovalStatusOrderByCreatedAtAsc(tenantId, ApprovalStatus.PENDING)
				.stream()
				.map(advisorMapper::toApprovalDto)
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<AdvisorApprovalDto> getAllAdvisors() {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		return advisorProfileRepository.findAllByTenantIdOrderByCreatedAtDesc(tenantId)
				.stream()
				.map(advisorMapper::toApprovalDto)
				.toList();
	}

	@Override
	@Transactional
	public AdvisorApprovalDto approveAdvisor(Long advisorProfileId, Long adminUserId) {
		return approveAdvisor(advisorProfileId, adminUserId, false);
	}

	@Override
	@Transactional
	public AdvisorApprovalDto approveAdvisor(Long advisorProfileId, Long adminUserId, boolean confirmUnverifiedEmail) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		AdvisorProfile profile = advisorProfileRepository.findByIdAndTenantId(advisorProfileId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Advisor profile not found in your organization."));
		tenantIsolationGuard.assertSameTenant(profile);

		User advisorUser = profile.getUser();
		if (!advisorUser.isEmailVerified()) {
			if (!confirmUnverifiedEmail) {
				throw new BusinessValidationException("Advisor must verify their email address before approval.");
			}
			advisorUser.setEmailVerified(true);
			if (advisorUser.getStatus() == UserStatus.PENDING_VERIFICATION) {
				advisorUser.setStatus(UserStatus.ACTIVE);
			}
			if (userRepository != null) {
				userRepository.save(advisorUser);
			}
			auditLogService.log(tenantId, adminUserId, RoleName.ROLE_ADMIN.name(),
					"ADVISOR_EMAIL_VERIFIED_BY_ADMIN", "User", String.valueOf(advisorUser.getId()), null,
					"Admin confirmed email verification for " + advisorUser.getEmail());
		} else if (advisorUser.getStatus() == UserStatus.PENDING_VERIFICATION) {
			advisorUser.setStatus(UserStatus.ACTIVE);
			if (userRepository != null) {
				userRepository.save(advisorUser);
			}
		}

		profile.setApprovalStatus(ApprovalStatus.APPROVED);
		profile.setApprovedByUserId(adminUserId);
		profile.setApprovedAt(Instant.now());
		profile = advisorProfileRepository.save(profile);

		auditLogService.log(tenantId, adminUserId, RoleName.ROLE_ADMIN.name(),
				"ADVISOR_APPROVED", "AdvisorProfile", String.valueOf(profile.getId()), null,
				"Approved advisor " + advisorUser.getEmail());

		emailGateway.sendEmail(
				advisorUser.getEmail(),
				"Krushi Mitra Advisor Application Approved",
				"<p>Hello " + advisorUser.getFullName() + ",</p>"
						+ "<p>Your agricultural advisor account has been approved. You may now log in.</p>"
		);

		return advisorMapper.toApprovalDto(profile);
	}

	@Override
	@Transactional
	public AdvisorApprovalDto rejectAdvisor(Long advisorProfileId, Long adminUserId) {
		Long tenantId = tenantIsolationGuard.requireCurrentTenantId();
		AdvisorProfile profile = advisorProfileRepository.findByIdAndTenantId(advisorProfileId, tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Advisor profile not found in your organization."));
		tenantIsolationGuard.assertSameTenant(profile);

		profile.setApprovalStatus(ApprovalStatus.REJECTED);
		profile.setApprovedByUserId(adminUserId);
		profile.setApprovedAt(Instant.now());
		profile = advisorProfileRepository.save(profile);

		auditLogService.log(tenantId, adminUserId, RoleName.ROLE_ADMIN.name(),
				"ADVISOR_REJECTED", "AdvisorProfile", String.valueOf(profile.getId()), null,
				"Rejected advisor " + profile.getUser().getEmail());

		return advisorMapper.toApprovalDto(profile);
	}
}
