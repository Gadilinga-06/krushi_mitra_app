package com.krushimitra.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.krushimitra.constants.ApprovalStatus;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.dto.AdvisorApprovalDto;
import com.krushimitra.entity.AdvisorProfile;
import com.krushimitra.entity.User;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.exception.TenantIsolationException;
import com.krushimitra.integration.EmailGateway;
import com.krushimitra.mapper.AdvisorMapper;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.AdvisorProfileRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AuditLogService;

@ExtendWith(MockitoExtension.class)
class AdvisorManagementServiceImplTest {

	@Mock
	private AdvisorProfileRepository advisorProfileRepository;

	@Mock
	private AdvisorMapper advisorMapper;

	@Mock
	private AuditLogService auditLogService;

	@Mock
	private EmailGateway emailGateway;

	@Mock
	private UserRepository userRepository;

	private AdvisorManagementServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new AdvisorManagementServiceImpl(
				advisorProfileRepository,
				new TenantIsolationGuard(),
				advisorMapper,
				auditLogService,
				emailGateway,
				userRepository
		);
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void approveAdvisorRejectsUnverifiedEmailByDefault() {
		TenantContext.setTenantId(1L);
		AdvisorProfile profile = createAdvisorProfile(10L, 3L, 1L, false, UserStatus.PENDING_VERIFICATION, ApprovalStatus.PENDING);

		when(advisorProfileRepository.findByIdAndTenantId(10L, 1L)).thenReturn(Optional.of(profile));

		BusinessValidationException ex = assertThrows(
				BusinessValidationException.class,
				() -> service.approveAdvisor(10L, 99L)
		);
		assertEquals("Advisor must verify their email address before approval.", ex.getMessage());

		verify(userRepository, never()).save(any());
		verify(advisorProfileRepository, never()).save(any());
		verify(emailGateway, never()).sendEmail(anyString(), anyString(), anyString());
	}

	@Test
	void approveAdvisorWithConfirmUnverifiedEmailVerifiesActivatesAndApproves() {
		TenantContext.setTenantId(1L);
		AdvisorProfile profile = createAdvisorProfile(1L, 3L, 1L, false, UserStatus.PENDING_VERIFICATION, ApprovalStatus.PENDING);
		User advisorUser = profile.getUser();

		when(advisorProfileRepository.findByIdAndTenantId(1L, 1L)).thenReturn(Optional.of(profile));
		when(advisorProfileRepository.save(any(AdvisorProfile.class))).thenAnswer(inv -> inv.getArgument(0));
		when(advisorMapper.toApprovalDto(any(AdvisorProfile.class))).thenAnswer(inv -> toDto(inv.getArgument(0)));

		AdvisorApprovalDto result = service.approveAdvisor(1L, 99L, true);

		assertTrue(advisorUser.isEmailVerified());
		assertEquals(UserStatus.ACTIVE, advisorUser.getStatus());
		assertEquals(ApprovalStatus.APPROVED, profile.getApprovalStatus());
		assertEquals(99L, profile.getApprovedByUserId());
		assertNotNull(profile.getApprovedAt());
		assertTrue(result.emailVerified());
		assertEquals("APPROVED", result.approvalStatus());

		verify(userRepository).save(advisorUser);
		verify(advisorProfileRepository).save(profile);
		verify(auditLogService).log(
				eq(1L), eq(99L), eq(RoleName.ROLE_ADMIN.name()),
				eq("ADVISOR_EMAIL_VERIFIED_BY_ADMIN"), eq("User"), eq("3"), isNull(), anyString()
		);
		verify(auditLogService).log(
				eq(1L), eq(99L), eq(RoleName.ROLE_ADMIN.name()),
				eq("ADVISOR_APPROVED"), eq("AdvisorProfile"), eq("1"), isNull(), anyString()
		);
		verify(emailGateway).sendEmail(
				eq("kavitha@agri.in"),
				eq("Krushi Mitra Advisor Application Approved"),
				anyString()
		);
	}

	@Test
	void approveAdvisorVerifiedPendingUserTransitionsStatusToActiveAndApproves() {
		TenantContext.setTenantId(1L);
		AdvisorProfile profile = createAdvisorProfile(2L, 4L, 1L, true, UserStatus.PENDING_VERIFICATION, ApprovalStatus.PENDING);
		User advisorUser = profile.getUser();

		when(advisorProfileRepository.findByIdAndTenantId(2L, 1L)).thenReturn(Optional.of(profile));
		when(advisorProfileRepository.save(any(AdvisorProfile.class))).thenAnswer(inv -> inv.getArgument(0));
		when(advisorMapper.toApprovalDto(any(AdvisorProfile.class))).thenAnswer(inv -> toDto(inv.getArgument(0)));

		AdvisorApprovalDto result = service.approveAdvisor(2L, 99L);

		assertEquals(UserStatus.ACTIVE, advisorUser.getStatus());
		assertEquals(ApprovalStatus.APPROVED, profile.getApprovalStatus());
		assertEquals("APPROVED", result.approvalStatus());

		verify(userRepository).save(advisorUser);
		verify(advisorProfileRepository).save(profile);
		verify(auditLogService, never()).log(
				any(), any(), any(), eq("ADVISOR_EMAIL_VERIFIED_BY_ADMIN"), any(), any(), any(), any()
		);
		verify(auditLogService).log(
				eq(1L), eq(99L), eq(RoleName.ROLE_ADMIN.name()),
				eq("ADVISOR_APPROVED"), eq("AdvisorProfile"), eq("2"), isNull(), anyString()
		);
		verify(emailGateway).sendEmail(
				eq("kavitha@agri.in"),
				eq("Krushi Mitra Advisor Application Approved"),
				anyString()
		);
	}

	@Test
	void approveAdvisorRejectsMissingOrCrossTenantProfile() {
		TenantContext.setTenantId(1L);
		when(advisorProfileRepository.findByIdAndTenantId(404L, 1L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> service.approveAdvisor(404L, 99L, true));

		AdvisorProfile otherTenantProfile = createAdvisorProfile(5L, 8L, 2L, false, UserStatus.PENDING_VERIFICATION, ApprovalStatus.PENDING);
		when(advisorProfileRepository.findByIdAndTenantId(5L, 1L)).thenReturn(Optional.of(otherTenantProfile));

		assertThrows(TenantIsolationException.class, () -> service.approveAdvisor(5L, 99L, true));
		verify(advisorProfileRepository, never()).save(any());
	}

	@Test
	void rejectAdvisorUpdatesStatusAndLogsAudit() {
		TenantContext.setTenantId(1L);
		AdvisorProfile profile = createAdvisorProfile(7L, 11L, 1L, false, UserStatus.PENDING_VERIFICATION, ApprovalStatus.PENDING);

		when(advisorProfileRepository.findByIdAndTenantId(7L, 1L)).thenReturn(Optional.of(profile));
		when(advisorProfileRepository.save(any(AdvisorProfile.class))).thenAnswer(inv -> inv.getArgument(0));
		when(advisorMapper.toApprovalDto(any(AdvisorProfile.class))).thenAnswer(inv -> toDto(inv.getArgument(0)));

		AdvisorApprovalDto result = service.rejectAdvisor(7L, 99L);

		assertEquals(ApprovalStatus.REJECTED, profile.getApprovalStatus());
		assertEquals(99L, profile.getApprovedByUserId());
		assertNotNull(profile.getApprovedAt());
		assertEquals("REJECTED", result.approvalStatus());
		verify(auditLogService).log(
				eq(1L), eq(99L), eq(RoleName.ROLE_ADMIN.name()),
				eq("ADVISOR_REJECTED"), eq("AdvisorProfile"), eq("7"), isNull(), anyString()
		);
	}

	private AdvisorProfile createAdvisorProfile(
			Long profileId,
			Long userId,
			Long tenantId,
			boolean emailVerified,
			UserStatus status,
			ApprovalStatus approvalStatus) {
		User user = new User();
		user.setId(userId);
		user.setTenantId(tenantId);
		user.setFullName("Dr. Kavitha");
		user.setEmail("kavitha@agri.in");
		user.setEmailVerified(emailVerified);
		user.setStatus(status);

		AdvisorProfile profile = new AdvisorProfile();
		profile.setId(profileId);
		profile.setTenantId(tenantId);
		profile.setUser(user);
		profile.setQualification("M.Sc. Agronomy");
		profile.setSpecialization("Soil Science");
		profile.setExperienceYears(6);
		profile.setDistrict("Mandya");
		profile.setState("Karnataka");
		profile.setApprovalStatus(approvalStatus);
		return profile;
	}

	private AdvisorApprovalDto toDto(AdvisorProfile profile) {
		User user = profile.getUser();
		return new AdvisorApprovalDto(
				profile.getId(),
				user.getId(),
				user.getFullName(),
				user.getEmail(),
				profile.getQualification(),
				profile.getSpecialization(),
				profile.getExperienceYears(),
				profile.getDistrict(),
				profile.getState(),
				user.isEmailVerified(),
				profile.getApprovalStatus().name(),
				Instant.now()
		);
	}
}
