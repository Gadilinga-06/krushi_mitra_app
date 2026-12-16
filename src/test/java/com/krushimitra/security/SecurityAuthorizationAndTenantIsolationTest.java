package com.krushimitra.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.krushimitra.config.AppProperties;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.controller.AdminApiController;
import com.krushimitra.controller.AdminDashboardController;
import com.krushimitra.controller.AdvisorApiController;
import com.krushimitra.controller.AdvisorDashboardController;
import com.krushimitra.controller.AuthApiController;
import com.krushimitra.controller.FarmerApiController;
import com.krushimitra.controller.FarmerDashboardController;
import com.krushimitra.dto.AdminDashboardStatsDto;
import com.krushimitra.dto.AdvisorDashboardStatsDto;
import com.krushimitra.dto.AiProviderSettingsDto;
import com.krushimitra.dto.FarmerDashboardDto;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.Tenant;
import com.krushimitra.entity.User;
import com.krushimitra.multitenancy.TenantResolverService;
import com.krushimitra.service.AdminDashboardService;
import com.krushimitra.service.AdvisorDashboardService;
import com.krushimitra.service.AdvisorManagementService;
import com.krushimitra.service.AuthService;
import com.krushimitra.service.DiseaseIdentificationService;
import com.krushimitra.service.FarmerDashboardService;
import com.krushimitra.service.TenantSubscriptionService;
import com.krushimitra.service.WeatherIntegrationService;

@WebMvcTest(controllers = {
		FarmerDashboardController.class,
		FarmerApiController.class,
		AdvisorDashboardController.class,
		AdvisorApiController.class,
		AdminDashboardController.class,
		AdminApiController.class,
		AuthApiController.class
})
@Import({
		SecurityConfig.class,
		JwtTokenProvider.class,
		JwtAuthenticationFilter.class,
		AuthenticatedTenantSyncFilter.class,
		RoleBasedAuthSuccessHandler.class,
		TenantContextFilter.class
})
@EnableConfigurationProperties(AppProperties.class)
class SecurityAuthorizationAndTenantIsolationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JwtTokenProvider jwtTokenProvider;

	@MockitoBean
	private TenantResolverService tenantResolverService;

	@MockitoBean
	private CustomUserDetailsService customUserDetailsService;

	@MockitoBean
	private AuthService authService;

	@MockitoBean
	private AdvisorManagementService advisorManagementService;

	@MockitoBean
	private AdminDashboardService adminDashboardService;

	@MockitoBean
	private FarmerDashboardService farmerDashboardService;

	@MockitoBean
	private AdvisorDashboardService advisorDashboardService;

	@MockitoBean
	private DiseaseIdentificationService diseaseIdentificationService;

	@MockitoBean
	private TenantSubscriptionService tenantSubscriptionService;

	@MockitoBean
	private WeatherIntegrationService weatherIntegrationService;

	private CustomUserPrincipal farmerPrincipal;
	private CustomUserPrincipal advisorPrincipal;
	private CustomUserPrincipal adminPrincipal;

	@BeforeEach
	void setUp() {
		Tenant defaultTenant = new Tenant();
		defaultTenant.setId(1L);
		defaultTenant.setCode("DEFAULT_PLATFORM");
		defaultTenant.setStatus(TenantStatus.ACTIVE);
		when(tenantResolverService.resolveActiveTenantByCodeOrDefault(any())).thenReturn(defaultTenant);
		when(tenantResolverService.resolveActiveTenantById(1L)).thenReturn(defaultTenant);

		when(advisorManagementService.getPendingAdvisors()).thenReturn(List.of());
		when(advisorManagementService.getAllAdvisors()).thenReturn(List.of());

		when(adminDashboardService.getStats()).thenReturn(new AdminDashboardStatsDto(5, 2, 1, 1, 1, 0));
		when(adminDashboardService.searchUsers(anyString(), anyString(), anyInt(), anyInt(), anyString(), anyString()))
				.thenReturn(Page.empty());
		when(adminDashboardService.getTenants(anyInt(), anyInt())).thenReturn(Page.empty());
		when(adminDashboardService.getSubscriptionPlans()).thenReturn(List.of());
		when(adminDashboardService.getSubscriptions(anyInt(), anyInt())).thenReturn(Page.empty());
		when(adminDashboardService.getCrops(anyInt(), anyInt())).thenReturn(Page.empty());
		when(adminDashboardService.getCommodities()).thenReturn(List.of());
		when(adminDashboardService.getSchemes(anyInt(), anyInt())).thenReturn(Page.empty());
		when(adminDashboardService.getAnnouncements(anyInt(), anyInt())).thenReturn(Page.empty());
		when(adminDashboardService.getAuditLogs(anyString(), anyInt(), anyInt())).thenReturn(Page.empty());
		when(diseaseIdentificationService.getManageableDiseaseCatalogue(anyInt(), anyInt())).thenReturn(Page.empty());
		when(diseaseIdentificationService.getAiProviderSettings())
				.thenReturn(new AiProviderSettingsDto("NONE", false, new BigDecimal("0.55"), false, false));

		when(farmerDashboardService.getDashboard(anyLong())).thenReturn(new FarmerDashboardDto(
				"Ramesh", "RA", "Mandya, Karnataka", "kn", 0L,
				List.of(), null, List.of(), List.of(), List.of(), List.of(),
				List.of(), List.of(), List.of(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
				List.of(), List.of(), List.of(), List.of(), List.of()
		));

		when(advisorDashboardService.getStats(anyLong())).thenReturn(
				new AdvisorDashboardStatsDto(4, 2, 2, 3, true, "9 AM - 6 PM"));
		when(advisorDashboardService.searchQueries(anyLong(), anyString(), anyString(), anyInt(), anyInt()))
				.thenReturn(Page.empty());
		when(advisorDashboardService.getDiseaseRecordsForReview(anyInt(), anyInt())).thenReturn(Page.empty());
		when(advisorDashboardService.getMyArticles(anyLong(), anyInt(), anyInt())).thenReturn(Page.empty());
		when(advisorDashboardService.getAssignedFarmers(anyLong())).thenReturn(List.of());

		farmerPrincipal = createPrincipal(10L, 1L, "Ramesh", null, "+919876543210", RoleName.ROLE_FARMER);
		advisorPrincipal = createPrincipal(20L, 1L, "Dr. Kavitha", "kavitha@agri.in", null, RoleName.ROLE_ADVISOR);
		adminPrincipal = createPrincipal(30L, 1L, "Admin", "admin@krushimitra.in", null, RoleName.ROLE_ADMIN);
	}

	@Test
	void unauthenticatedUserIsRedirectedFromProtectedDashboards() throws Exception {
		mockMvc.perform(get("/farmer/dashboard"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/login"));

		mockMvc.perform(get("/advisor/dashboard"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/login"));

		mockMvc.perform(get("/admin/dashboard"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/login"));
	}

	@Test
	void unauthenticatedApiCallsReturn401() throws Exception {
		mockMvc.perform(get("/api/admin/stats"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/api/farmer/dashboard"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/api/advisor/stats"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/api/auth/me"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void farmerCanAccessFarmerDashboardAndApiButNotAdminOrAdvisorRoutes() throws Exception {
		mockMvc.perform(get("/farmer/dashboard").with(user(farmerPrincipal)))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/farmer/dashboard").with(user(farmerPrincipal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.farmerName").value("Ramesh"));

		mockMvc.perform(get("/advisor/dashboard").with(user(farmerPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/admin/dashboard").with(user(farmerPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/admin/stats").with(user(farmerPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/advisor/stats").with(user(farmerPrincipal)))
				.andExpect(status().isForbidden());
	}

	@Test
	void advisorCanAccessAdvisorDashboardAndApiButNotAdminOrFarmerRoutes() throws Exception {
		mockMvc.perform(get("/advisor/dashboard").with(user(advisorPrincipal)))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/advisor/stats").with(user(advisorPrincipal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.pendingQueries").value(2));

		mockMvc.perform(get("/admin/dashboard").with(user(advisorPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/farmer/dashboard").with(user(advisorPrincipal)))
				.andExpect(status().isForbidden());
	}

	@Test
	void adminCanAccessAdminDashboardAndApiButNotFarmerOrAdvisorRoutes() throws Exception {
		mockMvc.perform(get("/admin/dashboard").with(user(adminPrincipal)))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/admin/stats").with(user(adminPrincipal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.totalFarmers").value(5));

		mockMvc.perform(get("/api/admin/tenants/usage").with(user(farmerPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/admin/tenants/usage").with(user(adminPrincipal)))
				.andExpect(status().isOk());

		mockMvc.perform(get("/farmer/dashboard").with(user(adminPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/advisor/dashboard").with(user(adminPrincipal)))
				.andExpect(status().isForbidden());
	}

	@Test
	void jwtAuthenticationWorksAndRejectsTamperedToken() throws Exception {
		String jwt = jwtTokenProvider.generateToken(farmerPrincipal);
		when(customUserDetailsService.loadUserByIdAndTenant(10L, 1L)).thenReturn(farmerPrincipal);

		mockMvc.perform(get("/api/auth/me")
				.header("Authorization", "Bearer " + jwt))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.id").value(10))
				.andExpect(jsonPath("$.data.tenantId").value(1));

		mockMvc.perform(get("/api/admin/advisors/pending")
				.header("Authorization", "Bearer " + jwt))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/auth/me")
				.header("Authorization", "Bearer " + jwt + "tampered"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void postWithoutCsrfOnWebRouteIsRejected() throws Exception {
		mockMvc.perform(post("/admin/advisors/99/approve").with(user(adminPrincipal)))
				.andExpect(status().isForbidden());
	}

	@Test
	void spoofedTenantHeaderCannotOverrideAuthenticatedJwtTenant() throws Exception {
		Tenant tenantTwo = new Tenant();
		tenantTwo.setId(2L);
		tenantTwo.setCode("TENANT_TWO");
		tenantTwo.setStatus(TenantStatus.ACTIVE);
		when(tenantResolverService.resolveActiveTenantByCodeOrDefault("TENANT_TWO")).thenReturn(tenantTwo);

		String jwt = jwtTokenProvider.generateToken(farmerPrincipal);
		when(customUserDetailsService.loadUserByIdAndTenant(10L, 1L)).thenReturn(farmerPrincipal);

		mockMvc.perform(get("/api/auth/me")
				.header("Authorization", "Bearer " + jwt)
				.header("X-Tenant-Code", "TENANT_TWO"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.tenantId").value(1));
	}

	private CustomUserPrincipal createPrincipal(
			Long userId,
			Long tenantId,
			String fullName,
			String email,
			String mobile,
			RoleName roleName) {
		User user = new User();
		user.setId(userId);
		user.setTenantId(tenantId);
		user.setFullName(fullName);
		user.setEmail(email);
		user.setMobileNumber(mobile);
		user.setStatus(UserStatus.ACTIVE);
		user.setEmailVerified(true);
		user.setMobileVerified(true);
		Role role = new Role();
		role.setName(roleName);
		user.setRoles(Set.of(role));
		return new CustomUserPrincipal(user, true);
	}
}
