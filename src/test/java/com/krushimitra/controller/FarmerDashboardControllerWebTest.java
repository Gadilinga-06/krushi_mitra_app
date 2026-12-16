package com.krushimitra.controller;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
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
import org.springframework.data.jpa.repository.Query;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.krushimitra.config.AppProperties;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.Tenant;
import com.krushimitra.entity.User;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.multitenancy.TenantResolverService;
import com.krushimitra.repository.FarmFieldRepository;
import com.krushimitra.security.AuthenticatedTenantSyncFilter;
import com.krushimitra.security.CustomUserDetailsService;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.security.JwtAuthenticationFilter;
import com.krushimitra.security.JwtTokenProvider;
import com.krushimitra.security.RoleBasedAuthSuccessHandler;
import com.krushimitra.security.SecurityConfig;
import com.krushimitra.security.TenantContextFilter;
import com.krushimitra.service.FarmerDashboardService;

@WebMvcTest(controllers = FarmerDashboardController.class)
@Import({
		SecurityConfig.class,
		JwtTokenProvider.class,
		JwtAuthenticationFilter.class,
		AuthenticatedTenantSyncFilter.class,
		RoleBasedAuthSuccessHandler.class,
		TenantContextFilter.class
})
@EnableConfigurationProperties(AppProperties.class)
class FarmerDashboardControllerWebTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private FarmerDashboardService farmerDashboardService;

	@MockitoBean
	private TenantResolverService tenantResolverService;

	@MockitoBean
	private CustomUserDetailsService customUserDetailsService;

	private CustomUserPrincipal farmerPrincipal;

	@BeforeEach
	void setUp() {
		Tenant defaultTenant = new Tenant();
		defaultTenant.setId(1L);
		defaultTenant.setCode("DEFAULT_PLATFORM");
		defaultTenant.setStatus(TenantStatus.ACTIVE);
		when(tenantResolverService.resolveActiveTenantByCodeOrDefault(any())).thenReturn(defaultTenant);

		User user = new User();
		user.setId(10L);
		user.setTenantId(1L);
		user.setFullName("Ramesh");
		user.setMobileNumber("+919876543210");
		user.setStatus(UserStatus.ACTIVE);
		user.setEmailVerified(true);
		user.setMobileVerified(true);
		Role role = new Role();
		role.setName(RoleName.ROLE_FARMER);
		user.setRoles(Set.of(role));
		farmerPrincipal = new CustomUserPrincipal(user, true);
	}

	@Test
	void farmFieldRepositoryFetchesFarmEagerlyForOpenInViewFalseSafety() throws Exception {
		var method = FarmFieldRepository.class.getMethod(
				"findAllByTenantIdAndFarmFarmerIdAndArchivedFalseOrderByNameAsc",
				Long.class,
				Long.class
		);
		Query query = method.getAnnotation(Query.class);
		assertTrue(query != null && query.value().contains("JOIN FETCH f.farm"));
	}

	@Test
	void postFarmerCropsSupportsReturnToCropsAndRedirectsBusinessErrorsCleanly() throws Exception {
		mockMvc.perform(post("/farmer/crops")
				.with(user(farmerPrincipal))
				.with(csrf())
				.param("fieldId", "1")
				.param("cropId", "1")
				.param("season", "Kharif")
				.param("sowingDate", "2026-12-06")
				.param("returnTo", "crops"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/farmer/crops"))
				.andExpect(flash().attribute("successMessage", "Crop cycle started!"));

		mockMvc.perform(post("/farmer/crops")
				.with(user(farmerPrincipal))
				.with(csrf())
				.param("fieldId", "1")
				.param("cropId", "1")
				.param("season", "Kharif")
				.param("sowingDate", "2026-12-06"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/farmer/dashboard#crops-section"))
				.andExpect(flash().attribute("successMessage", "Crop cycle started!"));

		doThrow(new BusinessValidationException("Expected harvest date cannot be earlier than sowing date."))
				.when(farmerDashboardService).addCropCycle(eq(10L), any());

		mockMvc.perform(post("/farmer/crops")
				.with(user(farmerPrincipal))
				.with(csrf())
				.param("fieldId", "1")
				.param("cropId", "1")
				.param("season", "Kharif")
				.param("sowingDate", "2026-12-06")
				.param("returnTo", "crops"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/farmer/crops"))
				.andExpect(flash().attribute("errorMessage", "Expected harvest date cannot be earlier than sowing date."));

		verify(farmerDashboardService, org.mockito.Mockito.times(3)).addCropCycle(eq(10L), any());
	}

	@Test
	void supportsAllFiveIndianLanguagesInDashboardAndSwitcher() throws Exception {
		when(farmerDashboardService.getDashboard(10L)).thenReturn(new com.krushimitra.dto.FarmerDashboardDto(
				"Ramesh", "R", "Mandya, Karnataka", "kn", 0L, List.of(), null,
				List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
				BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, List.of(),
				List.of(), List.of(), List.of(), List.of()
		));

		mockMvc.perform(get("/farmer/dashboard").param("lang", "hi").with(user(farmerPrincipal)))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("कृषि मित्र")));

		mockMvc.perform(get("/farmer/dashboard").param("lang", "te").with(user(farmerPrincipal)))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("కృషి మిత్ర")));

		mockMvc.perform(get("/farmer/dashboard").param("lang", "ta").with(user(farmerPrincipal)))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("கிருஷி மித்ரா")));

		mockMvc.perform(post("/farmer/language")
						.param("lang", "hi")
						.with(user(farmerPrincipal))
						.with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/farmer/dashboard?lang=hi"));
	}
}
