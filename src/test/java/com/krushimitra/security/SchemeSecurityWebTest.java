package com.krushimitra.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.krushimitra.config.AppProperties;
import com.krushimitra.constants.EligibilityStatus;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.controller.AdminSchemeApiController;
import com.krushimitra.controller.AdminSchemeController;
import com.krushimitra.controller.SchemeApiController;
import com.krushimitra.controller.SchemeController;
import com.krushimitra.dto.FarmerEligibilityProfileDto;
import com.krushimitra.dto.SchemeApplicationDto;
import com.krushimitra.dto.SchemeCompletenessStatsDto;
import com.krushimitra.dto.SchemeDetailDto;
import com.krushimitra.dto.SchemeEligibilityEvaluationDto;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.Tenant;
import com.krushimitra.entity.User;
import com.krushimitra.multitenancy.TenantResolverService;
import com.krushimitra.service.GovernmentSchemeService;
import com.krushimitra.service.GovernmentSchemeService.AuthorizedDocument;

@WebMvcTest(controllers = {
		SchemeController.class,
		SchemeApiController.class,
		AdminSchemeController.class,
		AdminSchemeApiController.class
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
class SchemeSecurityWebTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean private TenantResolverService tenantResolverService;
	@MockitoBean private CustomUserDetailsService customUserDetailsService;
	@MockitoBean private GovernmentSchemeService schemeService;

	private CustomUserPrincipal farmerPrincipal;
	private CustomUserPrincipal advisorPrincipal;
	private CustomUserPrincipal adminPrincipal;

	@BeforeEach
	void setUp() {
		Tenant tenant = new Tenant();
		tenant.setId(1L);
		tenant.setCode("DEFAULT_PLATFORM");
		tenant.setStatus(TenantStatus.ACTIVE);
		when(tenantResolverService.resolveActiveTenantByCodeOrDefault(any())).thenReturn(tenant);
		when(tenantResolverService.resolveActiveTenantById(1L)).thenReturn(tenant);

		when(schemeService.getFarmerEligibilityProfile(anyLong())).thenReturn(new FarmerEligibilityProfileDto(
				"Karnataka", "Mandya", "Kikkeri", "SMALL", new BigDecimal("3.0"), new BigDecimal("3.0"),
				"OWNER_CULTIVATOR", "CROP_FARMING", "Ragi", List.of("Ragi"), "GENERAL",
				"BELOW_2_LAKH", false, true, true, true, List.of()));
		when(schemeService.searchAndRecommendSchemes(anyLong(), anyString(), anyString(), anyString(), anyString(), anyString()))
				.thenReturn(List.of());
		when(schemeService.getFarmerApplications(anyLong())).thenReturn(List.of());
		when(schemeService.getFarmerDocuments(anyLong())).thenReturn(List.of());
		when(schemeService.getAllSchemesForAdmin()).thenReturn(List.of());
		when(schemeService.getSchemeCompletenessStats()).thenReturn(new SchemeCompletenessStatsDto(8, 8, 8, 8, 0));

		farmerPrincipal = createPrincipal(10L, 1L, "Ramesh", RoleName.ROLE_FARMER);
		advisorPrincipal = createPrincipal(20L, 1L, "Dr. Kavitha", RoleName.ROLE_ADVISOR);
		adminPrincipal = createPrincipal(30L, 1L, "Admin", RoleName.ROLE_ADMIN);
	}

	@Test
	void unauthenticatedRequestsAreBlocked() throws Exception {
		mockMvc.perform(get("/farmer/schemes"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/login"));

		mockMvc.perform(get("/api/farmer/schemes"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/admin/schemes"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/login"));
	}

	@Test
	void roleBasedAuthorizationEnforcesFarmerAndAdminIsolation() throws Exception {
		mockMvc.perform(get("/farmer/schemes").with(user(advisorPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/farmer/schemes/documents/1/download").with(user(adminPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/admin/schemes").with(user(farmerPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/admin/schemes").with(user(farmerPrincipal)))
				.andExpect(status().isForbidden());
	}

	@Test
	void farmerViewsSchemesDetailsAndPrivateEncryptedDocumentsWithNoStore() throws Exception {
		var eval = new SchemeEligibilityEvaluationDto(
				EligibilityStatus.LIKELY_ELIGIBLE, "Likely Eligible", "bg-success",
				List.of("State matches"), List.of(), List.of(), 70, "Informational guidance only.");
		when(schemeService.getSchemeDetailsForFarmer(10L, 1L)).thenReturn(new SchemeDetailDto(
				1L, "PM_KISAN", "PM-KISAN", null, "CENTRAL", null, null, null,
				new BigDecimal("0.01"), null, true, null, "CROP_FARMING", false, true,
				"Farmer Income Support", "Ministry of Agriculture", "Summary", null,
				"Eligibility", null, "Benefits", null, "Docs", null, "Process", null,
				"https://pmkisan.gov.in/", "PM-KISAN Official", null, null, LocalDate.now(),
				"ACTIVE", true, true, eval, null, List.of(), false, "Manual checklist notice"));
		when(schemeService.loadAuthorizedDocument(10L, 5L))
				.thenReturn(new AuthorizedDocument(new byte[] { 37, 80, 68, 70 }, "application/pdf", "rtc.pdf"));

		mockMvc.perform(get("/farmer/schemes").with(user(farmerPrincipal)))
				.andExpect(status().isOk());

		mockMvc.perform(get("/farmer/schemes/1").with(user(farmerPrincipal)))
				.andExpect(status().isOk());

		mockMvc.perform(get("/farmer/schemes/documents/5/download").with(user(farmerPrincipal)))
				.andExpect(status().isOk())
				.andExpect(header().string("Cache-Control", "no-store, private"))
				.andExpect(header().string("X-Content-Type-Options", "nosniff"));
	}

	@Test
	void csrfIsEnforcedAndAdminCanAccessSchemeGovernancePage() throws Exception {
		when(schemeService.saveOrUpdateApplication(anyLong(), anyLong(), any())).thenReturn(
				new SchemeApplicationDto(1L, 1L, "PM-KISAN", null, "https://pmkisan.gov.in/",
						"INTERESTED", null, null, null, null, 0, null));

		mockMvc.perform(post("/farmer/schemes/1/application").with(user(farmerPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/farmer/schemes/1/application")
						.param("status", "INTERESTED")
						.with(user(farmerPrincipal))
						.with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/farmer/schemes/1"));

		mockMvc.perform(get("/admin/schemes").with(user(adminPrincipal)))
				.andExpect(status().isOk());

		when(schemeService.isExternalSchemeSyncEnabled()).thenReturn(true);
		when(schemeService.syncFromMyScheme("Karnataka", 30L)).thenReturn(2);

		mockMvc.perform(post("/admin/schemes/sync")
						.param("state", "Karnataka")
						.with(user(adminPrincipal))
						.with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/schemes"));

		mockMvc.perform(post("/api/admin/schemes/sync")
						.param("state", "Karnataka")
						.with(user(adminPrincipal)))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/admin/schemes/sync")
						.with(user(farmerPrincipal)))
				.andExpect(status().isForbidden());
	}

	private CustomUserPrincipal createPrincipal(Long id, Long tenantId, String name, RoleName roleName) {
		User user = new User();
		user.setId(id);
		user.setTenantId(tenantId);
		user.setFullName(name);
		user.setStatus(UserStatus.ACTIVE);
		Role role = new Role();
		role.setName(roleName);
		user.setRoles(Set.of(role));
		return new CustomUserPrincipal(user, true);
	}
}
