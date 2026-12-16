package com.krushimitra.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.krushimitra.constants.ApprovalStatus;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.SubscriptionStatus;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.dto.AdminDashboardStatsDto;
import com.krushimitra.entity.User;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.TenantIsolationException;
import com.krushimitra.mapper.UserMapper;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.multitenancy.TenantIsolationGuard;
import com.krushimitra.repository.AdvisorProfileRepository;
import com.krushimitra.repository.AgriculturalAnnouncementRepository;
import com.krushimitra.repository.AuditLogRepository;
import com.krushimitra.repository.CommodityRepository;
import com.krushimitra.repository.CropRepository;
import com.krushimitra.repository.FarmRepository;
import com.krushimitra.repository.GovernmentSchemeRepository;
import com.krushimitra.repository.SubscriptionPlanRepository;
import com.krushimitra.repository.SubscriptionRepository;
import com.krushimitra.repository.TenantRepository;
import com.krushimitra.repository.UserRepository;
import com.krushimitra.service.AuditLogService;

@ExtendWith(MockitoExtension.class)
class AdminDashboardServiceImplTest {

	@Mock private UserRepository userRepository;
	@Mock private AdvisorProfileRepository advisorProfileRepository;
	@Mock private TenantRepository tenantRepository;
	@Mock private SubscriptionPlanRepository subscriptionPlanRepository;
	@Mock private SubscriptionRepository subscriptionRepository;
	@Mock private FarmRepository farmRepository;
	@Mock private CropRepository cropRepository;
	@Mock private CommodityRepository commodityRepository;
	@Mock private GovernmentSchemeRepository governmentSchemeRepository;
	@Mock private AgriculturalAnnouncementRepository announcementRepository;
	@Mock private AuditLogRepository auditLogRepository;
	@Mock private AuditLogService auditLogService;

	private AdminDashboardServiceImpl service;

	@BeforeEach
	void setUp() {
		service = new AdminDashboardServiceImpl(
				userRepository, advisorProfileRepository, tenantRepository,
				subscriptionPlanRepository, subscriptionRepository, farmRepository,
				cropRepository, commodityRepository, governmentSchemeRepository,
				announcementRepository, auditLogRepository, new TenantIsolationGuard(),
				new UserMapper(), auditLogService
		);
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void computesStatsFromDatabaseForCurrentTenant() {
		TenantContext.setTenantId(1L);
		when(userRepository.countByTenantIdAndRoleName(1L, RoleName.ROLE_FARMER)).thenReturn(42L);
		when(userRepository.countByTenantIdAndRoleName(1L, RoleName.ROLE_ADVISOR)).thenReturn(7L);
		when(tenantRepository.count()).thenReturn(3L);
		when(subscriptionRepository.countByStatus(SubscriptionStatus.ACTIVE)).thenReturn(2L);
		when(advisorProfileRepository.countByTenantIdAndApprovalStatus(1L, ApprovalStatus.PENDING)).thenReturn(1L);
		when(userRepository.countByTenantIdAndStatus(1L, UserStatus.SUSPENDED)).thenReturn(4L);

		AdminDashboardStatsDto stats = service.getStats();
		assertEquals(42L, stats.totalFarmers());
		assertEquals(7L, stats.totalAdvisors());
		assertEquals(3L, stats.totalTenants());
		assertEquals(2L, stats.activeSubscriptions());
		assertEquals(1L, stats.pendingAdvisors());
		assertEquals(4L, stats.suspendedAccounts());
	}

	@Test
	void blocksSelfSuspensionAndCrossTenantTenantUpdate() {
		TenantContext.setTenantId(2L);
		assertThrows(BusinessValidationException.class,
				() -> service.updateUserStatus(50L, UserStatus.SUSPENDED, 50L));
		assertThrows(TenantIsolationException.class,
				() -> service.updateTenantStatus(1L, TenantStatus.SUSPENDED, 50L));
	}

	@Test
	void updatesUserStatusWithinSameTenant() {
		TenantContext.setTenantId(1L);
		User target = new User();
		target.setId(15L);
		target.setTenantId(1L);
		target.setFullName("Farmer One");
		target.setStatus(UserStatus.ACTIVE);

		when(userRepository.findByIdAndTenantId(15L, 1L)).thenReturn(Optional.of(target));
		when(userRepository.save(target)).thenReturn(target);

		var updated = service.updateUserStatus(15L, UserStatus.SUSPENDED, 99L);
		assertEquals("SUSPENDED", updated.status());
	}
}
