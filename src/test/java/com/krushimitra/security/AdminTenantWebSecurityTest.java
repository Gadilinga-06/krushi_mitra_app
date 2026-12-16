package com.krushimitra.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.krushimitra.config.AppProperties;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.controller.AdminApiController;
import com.krushimitra.controller.AdminDashboardController;
import com.krushimitra.controller.AuthApiController;
import com.krushimitra.dto.SubscriptionPlanDetailDto;
import com.krushimitra.dto.SubscriptionSummaryDto;
import com.krushimitra.dto.TenantUsageDto;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.Tenant;
import com.krushimitra.entity.User;
import com.krushimitra.multitenancy.TenantResolverService;
import com.krushimitra.service.AdminDashboardService;
import com.krushimitra.service.AdvisorManagementService;
import com.krushimitra.service.AuthService;
import com.krushimitra.service.DiseaseIdentificationService;
import com.krushimitra.service.TenantSubscriptionService;
import com.krushimitra.service.WeatherIntegrationService;

@WebMvcTest(controllers = { AdminDashboardController.class, AdminApiController.class, AuthApiController.class })
@Import({
		SecurityConfig.class,
		JwtTokenProvider.class,
		JwtAuthenticationFilter.class,
		AuthenticatedTenantSyncFilter.class,
		RoleBasedAuthSuccessHandler.class,
		TenantContextFilter.class
})
@EnableConfigurationProperties(AppProperties.class)
class AdminTenantWebSecurityTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean private TenantResolverService tenantResolverService;
	@MockitoBean private CustomUserDetailsService customUserDetailsService;
	@MockitoBean private AdvisorManagementService advisorManagementService;
	@MockitoBean private AdminDashboardService adminDashboardService;
	@MockitoBean private DiseaseIdentificationService diseaseIdentificationService;
	@MockitoBean private AuthService authService;
	@MockitoBean private TenantSubscriptionService tenantSubscriptionService;
	@MockitoBean private WeatherIntegrationService weatherIntegrationService;

	private CustomUserPrincipal farmerPrincipal;
	private CustomUserPrincipal adminPrincipal;
	private TenantUsageDto sampleUsage;

	@BeforeEach
	void setUp() {
		Tenant defaultTenant = new Tenant();
		defaultTenant.setId(1L);
		defaultTenant.setCode("DEFAULT_PLATFORM");
		defaultTenant.setStatus(TenantStatus.ACTIVE);
		when(tenantResolverService.resolveActiveTenantByCodeOrDefault(any())).thenReturn(defaultTenant);
		when(tenantResolverService.resolveActiveTenantById(1L)).thenReturn(defaultTenant);

		sampleUsage = new TenantUsageDto(
				1L, "DEFAULT_PLATFORM", "Krushi Mitra Platform", "PLATFORM",
				"admin@krushimitra.local", "9999999999", "Karnataka", "Mandya", "ACTIVE",
				1L, 1L, "FREE_FARMER", "Free Plan", "ACTIVE", "ANNUAL",
				LocalDate.now(), LocalDate.now().plusYears(1), false,
				5, 100000, 2, 500, 8, 5, 1, 10, true, "kn", true, true, "");

		when(tenantSubscriptionService.getTenantUsage(1L)).thenReturn(sampleUsage);
		when(tenantSubscriptionService.getManageableTenantUsages()).thenReturn(List.of(sampleUsage));
		when(tenantSubscriptionService.getPlans(false)).thenReturn(List.of(
				new SubscriptionPlanDetailDto(1L, "FPO_STANDARD", "FPO Standard", "Standard FPO plan",
						new BigDecimal("1999"), new BigDecimal("19990"), 1000, 25, 15, 50, true, true)));
		when(tenantSubscriptionService.getPlans(true)).thenReturn(List.of());
		when(tenantSubscriptionService.assignOrRenewSubscription(any(), anyLong())).thenReturn(
				new SubscriptionSummaryDto(2L, 1L, "Krushi Mitra Platform", "FPO Standard",
						"ACTIVE", "MONTHLY", LocalDate.now(), LocalDate.now().plusMonths(1), true));

		farmerPrincipal = buildPrincipal(10L, 1L, "Farmer", RoleName.ROLE_FARMER);
		adminPrincipal = buildPrincipal(30L, 1L, "Admin", RoleName.ROLE_ADMIN);
	}

	@Test
	void enforcesAdminRbacAndCsrfOnTenantAndSubscriptionConsole() throws Exception {
		mockMvc.perform(get("/admin/tenants"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/login"));

		mockMvc.perform(get("/admin/tenants").with(user(farmerPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/admin/tenants").with(user(adminPrincipal)))
				.andExpect(status().isOk());

		mockMvc.perform(post("/admin/subscriptions/assign")
						.param("tenantId", "1")
						.param("planId", "1")
						.with(user(adminPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/admin/subscriptions/assign")
						.param("tenantId", "1")
						.param("planId", "1")
						.param("billingCycle", "MONTHLY")
						.with(user(adminPrincipal))
						.with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/tenants"));
	}

	@Test
	void publicTenantOnboardingAndAdminApiRespectSecurity() throws Exception {
		when(tenantSubscriptionService.onboardTenantOrganization(any())).thenReturn(sampleUsage);

		mockMvc.perform(get("/api/auth/plans"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true));

		String payload = """
				{
				  "code": "KAVERI_FPO",
				  "name": "Kaveri Farmers Producer Org",
				  "organizationType": "FPO",
				  "contactEmail": "info@kaverifpo.in",
				  "state": "Karnataka",
				  "adminFullName": "Mahesh",
				  "adminEmail": "admin@kaverifpo.in",
				  "adminPassword": "Password@123",
				  "confirmPassword": "Password@123"
				}
				""";

		mockMvc.perform(post("/api/auth/tenant/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(payload))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.success").value(true));

		mockMvc.perform(get("/api/admin/plans").with(user(farmerPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/admin/plans").with(user(adminPrincipal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[0].code").value("FPO_STANDARD"));
	}

	@Test
	void adminCanApproveVerifiedAndConfirmUnverifiedAdvisorsWhileNonAdminIsBlocked() throws Exception {
		var pendingUnverified = new com.krushimitra.dto.AdvisorApprovalDto(
				1L,
				3L,
				"Dr. Kavitha",
				"kavitha@agri.in",
				"M.Sc. Agronomy",
				"Soil Science",
				6,
				"Mandya",
				"Karnataka",
				false,
				"PENDING",
				java.time.Instant.now()
		);
		var approvedDto = new com.krushimitra.dto.AdvisorApprovalDto(
				1L,
				3L,
				"Dr. Kavitha",
				"kavitha@agri.in",
				"M.Sc. Agronomy",
				"Soil Science",
				6,
				"Mandya",
				"Karnataka",
				true,
				"APPROVED",
				java.time.Instant.now()
		);

		when(adminDashboardService.getStats()).thenReturn(new com.krushimitra.dto.AdminDashboardStatsDto(5, 2, 1, 1, 1, 0));
		when(adminDashboardService.searchUsers(
				org.mockito.ArgumentMatchers.anyString(),
				org.mockito.ArgumentMatchers.anyString(),
				org.mockito.ArgumentMatchers.anyInt(),
				org.mockito.ArgumentMatchers.anyInt(),
				org.mockito.ArgumentMatchers.anyString(),
				org.mockito.ArgumentMatchers.anyString()
		)).thenReturn(org.springframework.data.domain.Page.empty());
		when(advisorManagementService.getPendingAdvisors()).thenReturn(java.util.List.of(pendingUnverified));
		when(advisorManagementService.getAllAdvisors()).thenReturn(java.util.List.of(pendingUnverified));
		when(adminDashboardService.getTenants(org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt()))
				.thenReturn(org.springframework.data.domain.Page.empty());
		when(adminDashboardService.getSubscriptionPlans()).thenReturn(java.util.List.of());
		when(adminDashboardService.getSubscriptions(org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt()))
				.thenReturn(org.springframework.data.domain.Page.empty());
		when(adminDashboardService.getCrops(org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt()))
				.thenReturn(org.springframework.data.domain.Page.empty());
		when(adminDashboardService.getCommodities()).thenReturn(java.util.List.of());
		when(adminDashboardService.getSchemes(org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt()))
				.thenReturn(org.springframework.data.domain.Page.empty());
		when(adminDashboardService.getAnnouncements(org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt()))
				.thenReturn(org.springframework.data.domain.Page.empty());
		when(adminDashboardService.getAuditLogs(
				org.mockito.ArgumentMatchers.anyString(),
				org.mockito.ArgumentMatchers.anyInt(),
				org.mockito.ArgumentMatchers.anyInt()
		)).thenReturn(org.springframework.data.domain.Page.empty());
		when(diseaseIdentificationService.getManageableDiseaseCatalogue(
				org.mockito.ArgumentMatchers.anyInt(),
				org.mockito.ArgumentMatchers.anyInt()
		)).thenReturn(org.springframework.data.domain.Page.empty());
		when(diseaseIdentificationService.getAiProviderSettings()).thenReturn(
				new com.krushimitra.dto.AiProviderSettingsDto("NONE", false, new java.math.BigDecimal("0.55"), false, false)
		);

		when(advisorManagementService.approveAdvisor(1L, adminPrincipal.getUserId())).thenReturn(approvedDto);
		when(advisorManagementService.approveAdvisor(1L, adminPrincipal.getUserId(), true)).thenReturn(approvedDto);

		mockMvc.perform(get("/admin/dashboard").with(user(adminPrincipal)))
				.andExpect(status().isOk())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
						.string(org.hamcrest.Matchers.containsString("Verify &amp; Approve")))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
						.string(org.hamcrest.Matchers.containsString("name=\"confirmUnverifiedEmail\" value=\"true\"")))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
						.string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("disabled=\"disabled\">Verify"))));

		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/admin/advisors/1/approve")
				.with(user(adminPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/admin/advisors/1/approve")
				.with(user(farmerPrincipal))
				.with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()))
				.andExpect(status().isForbidden());

		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/admin/advisors/1/approve")
				.with(user(adminPrincipal))
				.with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl("/admin/dashboard#advisors-section"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash().attribute("successMessage", "Advisor approved successfully."));

		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/admin/advisors/1/approve")
				.param("confirmUnverifiedEmail", "true")
				.with(user(adminPrincipal))
				.with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl("/admin/dashboard#advisors-section"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash().attribute("successMessage", "Advisor approved successfully."));

		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/admin/advisors/1/approve")
				.param("confirmUnverifiedEmail", "true")
				.with(user(farmerPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/admin/advisors/1/approve")
				.param("confirmUnverifiedEmail", "true")
				.with(user(adminPrincipal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.emailVerified").value(true))
				.andExpect(jsonPath("$.data.approvalStatus").value("APPROVED"));

		org.mockito.Mockito.verify(advisorManagementService).approveAdvisor(1L, adminPrincipal.getUserId());
		org.mockito.Mockito.verify(advisorManagementService, org.mockito.Mockito.times(2))
				.approveAdvisor(1L, adminPrincipal.getUserId(), true);
	}

	private CustomUserPrincipal buildPrincipal(Long id, Long tenantId, String name, RoleName roleName) {
		User user = new User();
		user.setId(id);
		user.setTenantId(tenantId);
		user.setFullName(name);
		user.setStatus(UserStatus.ACTIVE);
		user.setEmailVerified(true);
		Role role = new Role();
		role.setName(roleName);
		user.setRoles(Set.of(role));
		return new CustomUserPrincipal(user, true);
	}
}
