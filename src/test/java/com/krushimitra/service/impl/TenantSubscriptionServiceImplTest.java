package com.krushimitra.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.krushimitra.constants.NotificationPriority;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.SubscriptionStatus;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.dto.SubscriptionPlanRequest;
import com.krushimitra.dto.TenantOnboardingRequest;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.Subscription;
import com.krushimitra.entity.SubscriptionPlan;
import com.krushimitra.entity.Tenant;
import com.krushimitra.entity.User;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.TenantIsolationException;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.DiseaseRecordRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.RoleRepository;
import com.krushimitra.repository.SubscriptionPlanRepository;
import com.krushimitra.repository.SubscriptionRepository;
import com.krushimitra.repository.TenantRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AuditLogService;
import com.krushimitra.service.NotificationDispatchService;
import com.krushimitra.utils.DateTimeUtils;

@ExtendWith(MockitoExtension.class)
class TenantSubscriptionServiceImplTest {

	@Mock private TenantRepository tenantRepository;
	@Mock private SubscriptionPlanRepository planRepository;
	@Mock private SubscriptionRepository subscriptionRepository;
	@Mock private UserRepository userRepository;
	@Mock private RoleRepository roleRepository;
	@Mock private FarmRepository farmRepository;
	@Mock private DiseaseRecordRepository diseaseRecordRepository;
	@Mock private AuditLogService auditLogService;
	@Mock private NotificationDispatchService notificationDispatchService;

	private PasswordEncoder passwordEncoder;
	private TenantSubscriptionServiceImpl service;

	@BeforeEach
	void setUp() {
		passwordEncoder = new BCryptPasswordEncoder(4);
		service = new TenantSubscriptionServiceImpl(
				tenantRepository,
				planRepository,
				subscriptionRepository,
				userRepository,
				roleRepository,
				farmRepository,
				diseaseRecordRepository,
				passwordEncoder,
				new TenantIsolationGuard(),
				auditLogService,
				notificationDispatchService
		);
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void onboardTenantOrganizationCreatesTenantTrialSubscriptionAndAdminUser() {
		SubscriptionPlan plan = buildPlan(2L, "FPO_STANDARD", 1000, 25, 15, 50, true);
		Role adminRole = new Role();
		adminRole.setName(RoleName.ROLE_ADMIN);

		when(tenantRepository.existsByCodeIgnoreCase("MANDYA_FPO")).thenReturn(false);
		when(userRepository.existsByEmailIgnoreCase("lead@mandyafpo.in")).thenReturn(false);
		when(planRepository.findByCodeIgnoreCase("FPO_STANDARD")).thenReturn(Optional.of(plan));
		when(tenantRepository.save(any(Tenant.class))).thenAnswer(inv -> {
			Tenant t = inv.getArgument(0);
			t.setId(20L);
			return t;
		});
		TenantContext.setTenantId(1L);
		when(roleRepository.findByName(RoleName.ROLE_ADMIN)).thenReturn(Optional.of(adminRole));
		when(userRepository.save(any(User.class))).thenAnswer(inv -> {
			assertEquals(20L, TenantContext.getTenantId());
			User u = inv.getArgument(0);
			assertEquals(20L, u.getTenantId());
			u.setId(200L);
			return u;
		});
		when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> {
			Subscription s = inv.getArgument(0);
			s.setId(300L);
			return s;
		});

		TenantOnboardingRequest req = new TenantOnboardingRequest();
		req.setCode("mandya_fpo");
		req.setName("Mandya FPO");
		req.setOrganizationType("FPO");
		req.setContactEmail("info@mandyafpo.in");
		req.setState("Karnataka");
		req.setDistrict("Mandya");
		req.setPlanCode("FPO_STANDARD");
		req.setAdminFullName("Suresh Kumar");
		req.setAdminEmail("lead@mandyafpo.in");
		req.setAdminPassword("Strong@123");
		req.setConfirmPassword("Strong@123");

		var usage = service.onboardTenantOrganization(req);
		assertEquals(1L, TenantContext.getTenantId());
		assertEquals("MANDYA_FPO", usage.tenantCode());
		assertEquals("TRIAL", usage.subscriptionStatus());
		assertEquals(DateTimeUtils.todayIst().plusDays(14), usage.endDate());
		verify(auditLogService).log(eq(20L), eq(200L), eq("ROLE_ADMIN"), eq("TENANT_SELF_ONBOARDED"),
				eq("Tenant"), eq("20"), eq(null), any());
	}

	@Test
	void enforcesPlanQuotasAndBlocksExpiredSubscriptionsAndCrossTenantAccess() {
		SubscriptionPlan restrictedPlan = buildPlan(3L, "BASIC", 10, 2, 2, 5, false);
		Tenant fpo = new Tenant();
		fpo.setId(5L);
		fpo.setCode("HASSAN_FPO");
		fpo.setName("Hassan FPO");
		fpo.setStatus(TenantStatus.ACTIVE);

		Subscription activeSub = new Subscription();
		activeSub.setId(50L);
		activeSub.setTenant(fpo);
		activeSub.setPlan(restrictedPlan);
		activeSub.setStatus(SubscriptionStatus.ACTIVE);
		activeSub.setStartDate(DateTimeUtils.todayIst().minusDays(5));
		activeSub.setEndDate(DateTimeUtils.todayIst().plusDays(25));

		when(subscriptionRepository.findTopByTenantIdOrderByEndDateDescIdDesc(5L))
				.thenReturn(Optional.of(activeSub));
		when(userRepository.countByTenantIdAndRoleName(5L, RoleName.ROLE_FARMER)).thenReturn(10L);
		when(farmRepository.countByTenantIdAndFarmerIdAndArchivedFalse(5L, 99L)).thenReturn(2L);
		when(diseaseRecordRepository.countByTenantIdAndCreatedAtAfter(eq(5L), any())).thenReturn(5L);

		assertThrows(BusinessValidationException.class, () -> service.assertCanRegisterFarmer(5L));
		assertThrows(BusinessValidationException.class, () -> service.assertCanCreateFarm(5L, 99L));
		assertThrows(BusinessValidationException.class, () -> service.assertCanRunAiDiseaseScan(5L));
		assertThrows(BusinessValidationException.class, () -> service.assertVoiceAssistantEnabled(5L));

		activeSub.setStatus(SubscriptionStatus.EXPIRED);
		assertThrows(BusinessValidationException.class, () -> service.assertCanCreateFarm(5L, 99L));

		// Tenant-scoped admin (tenant 5) cannot save global plans or read tenant 6
		TenantContext.setTenantId(5L);
		SubscriptionPlanRequest planReq = new SubscriptionPlanRequest();
		planReq.setCode("NEW_PLAN");
		planReq.setName("New Plan");
		planReq.setMonthlyPrice(BigDecimal.TEN);
		planReq.setAnnualPrice(BigDecimal.valueOf(100));
		assertThrows(TenantIsolationException.class, () -> service.savePlan(planReq, 1L));
		assertThrows(TenantIsolationException.class, () -> service.getTenantUsage(6L));
	}

	@Test
	void lifecycleProcessorAutoRenewsExpiresAndNotifiesTenantAdmins() {
		SubscriptionPlan plan = buildPlan(2L, "FPO_STANDARD", 1000, 25, 15, 50, true);
		Tenant tenantA = new Tenant();
		tenantA.setId(11L);
		tenantA.setCode("TENANT_A");
		tenantA.setName("Tenant A");

		Subscription expiring = new Subscription();
		expiring.setId(71L);
		expiring.setTenant(tenantA);
		expiring.setPlan(plan);
		expiring.setStatus(SubscriptionStatus.ACTIVE);
		expiring.setBillingCycle("MONTHLY");
		expiring.setStartDate(DateTimeUtils.todayIst().minusMonths(1));
		expiring.setEndDate(DateTimeUtils.todayIst().minusDays(1));
		expiring.setAutoRenew(false);

		Subscription autoRenewing = new Subscription();
		autoRenewing.setId(72L);
		autoRenewing.setTenant(tenantA);
		autoRenewing.setPlan(plan);
		autoRenewing.setStatus(SubscriptionStatus.ACTIVE);
		autoRenewing.setBillingCycle("ANNUAL");
		LocalDate oldEnd = DateTimeUtils.todayIst().minusDays(1);
		autoRenewing.setStartDate(oldEnd.minusYears(1));
		autoRenewing.setEndDate(oldEnd);
		autoRenewing.setAutoRenew(true);

		User tenantAdmin = new User();
		tenantAdmin.setId(501L);
		tenantAdmin.setTenantId(11L);
		tenantAdmin.setStatus(UserStatus.ACTIVE);

		when(subscriptionRepository.findAllByStatusInAndEndDateBefore(any(), any()))
				.thenReturn(List.of(expiring, autoRenewing));
		when(subscriptionRepository.findAllByStatusInAndEndDateBetweenAndExpiryReminderSentAtIsNull(any(), any(), any()))
				.thenReturn(List.of());
		when(userRepository.findUsersByTenantAndRoleAndStatus(11L, RoleName.ROLE_ADMIN, UserStatus.ACTIVE))
				.thenReturn(List.of(tenantAdmin));

		int count = service.processSubscriptionLifecycle();
		assertEquals(2, count);
		assertEquals(SubscriptionStatus.EXPIRED, expiring.getStatus());
		assertEquals(SubscriptionStatus.ACTIVE, autoRenewing.getStatus());
		assertTrue(autoRenewing.getEndDate().isAfter(oldEnd));
		assertNotNull(autoRenewing.getStartDate());
		verify(notificationDispatchService).dispatch(
				eq(tenantAdmin), any(), eq(NotificationPriority.URGENT),
				eq("Subscription Expired"), any(), eq("/admin/tenants"), eq(24L));
	}

	private SubscriptionPlan buildPlan(
			Long id, String code, int maxFarmers, int maxAdvisors,
			int maxFarmsPerFarmer, int maxAiScansPerMonth, boolean voiceEnabled) {
		SubscriptionPlan plan = new SubscriptionPlan();
		plan.setId(id);
		plan.setCode(code);
		plan.setName(code);
		plan.setMonthlyPrice(BigDecimal.valueOf(999));
		plan.setAnnualPrice(BigDecimal.valueOf(9999));
		plan.setMaxFarmers(maxFarmers);
		plan.setMaxAdvisors(maxAdvisors);
		plan.setMaxFarmsPerFarmer(maxFarmsPerFarmer);
		plan.setMaxAiScansPerMonth(maxAiScansPerMonth);
		plan.setVoiceAssistantEnabled(voiceEnabled);
		plan.setActive(true);
		return plan;
	}
}
