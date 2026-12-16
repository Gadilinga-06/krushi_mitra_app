package com.krushimitra.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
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
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.controller.FarmOperationsApiController;
import com.krushimitra.controller.FarmOperationsController;
import com.krushimitra.dto.FarmOperationsSummaryDto;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.Tenant;
import com.krushimitra.entity.User;
import com.krushimitra.multitenancy.TenantResolverService;
import com.krushimitra.service.FarmManagementService;
import com.krushimitra.service.FarmOperationsService;

@WebMvcTest(controllers = { FarmOperationsController.class, FarmOperationsApiController.class })
@Import({
		SecurityConfig.class,
		JwtTokenProvider.class,
		JwtAuthenticationFilter.class,
		AuthenticatedTenantSyncFilter.class,
		RoleBasedAuthSuccessHandler.class,
		TenantContextFilter.class
})
@EnableConfigurationProperties(AppProperties.class)
class FarmOperationsSecurityWebTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean private TenantResolverService tenantResolverService;
	@MockitoBean private CustomUserDetailsService customUserDetailsService;
	@MockitoBean private FarmOperationsService farmOperationsService;
	@MockitoBean private FarmManagementService farmManagementService;

	private CustomUserPrincipal farmerPrincipal;
	private CustomUserPrincipal advisorPrincipal;

	@BeforeEach
	void setUp() {
		Tenant defaultTenant = new Tenant();
		defaultTenant.setId(1L);
		defaultTenant.setCode("DEFAULT_PLATFORM");
		defaultTenant.setStatus(TenantStatus.ACTIVE);
		when(tenantResolverService.resolveActiveTenantByCodeOrDefault(any())).thenReturn(defaultTenant);

		when(farmOperationsService.getOperationsSummary(anyLong())).thenReturn(
				new FarmOperationsSummaryDto(
						BigDecimal.ZERO, BigDecimal.ZERO, 0, 0, List.of(), List.of(), List.of()));
		when(farmManagementService.getFarmerFarms(anyLong(), anyBoolean())).thenReturn(List.of());

		farmerPrincipal = buildPrincipal(10L, RoleName.ROLE_FARMER);
		advisorPrincipal = buildPrincipal(20L, RoleName.ROLE_ADVISOR);
	}

	@Test
	void enforcesFarmerRbacAndCsrfOnOperationsEndpoints() throws Exception {
		mockMvc.perform(get("/farmer/operations"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/login"));

		mockMvc.perform(get("/farmer/operations").with(user(advisorPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/farmer/operations").with(user(farmerPrincipal)))
				.andExpect(status().isOk());

		mockMvc.perform(post("/farmer/operations/labour")
						.param("workerName", "Kiran")
						.param("workType", "Weeding")
						.param("wageAmount", "500")
						.with(user(farmerPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/farmer/operations/labour")
						.param("workerName", "Kiran")
						.param("workType", "Weeding")
						.param("wageAmount", "500")
						.with(user(farmerPrincipal))
						.with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/farmer/operations"));

		mockMvc.perform(get("/api/farmer/operations"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/api/farmer/operations").with(user(farmerPrincipal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true));
	}

	private CustomUserPrincipal buildPrincipal(Long id, RoleName roleName) {
		User user = new User();
		user.setId(id);
		user.setTenantId(1L);
		user.setFullName("Test User " + id);
		user.setStatus(UserStatus.ACTIVE);
		Role role = new Role();
		role.setName(roleName);
		user.setRoles(Set.of(role));
		return new CustomUserPrincipal(user, true);
	}
}
