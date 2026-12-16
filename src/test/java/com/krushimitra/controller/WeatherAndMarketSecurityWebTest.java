package com.krushimitra.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
import com.krushimitra.dto.MarketPriceFilterOptionsDto;
import com.krushimitra.dto.WeatherDashboardDto;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.Tenant;
import com.krushimitra.entity.User;
import com.krushimitra.multitenancy.TenantResolverService;
import com.krushimitra.security.AuthenticatedTenantSyncFilter;
import com.krushimitra.security.CustomUserDetailsService;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.security.JwtAuthenticationFilter;
import com.krushimitra.security.JwtTokenProvider;
import com.krushimitra.security.RoleBasedAuthSuccessHandler;
import com.krushimitra.security.SecurityConfig;
import com.krushimitra.security.TenantContextFilter;
import com.krushimitra.service.MarketPriceIntegrationService;
import com.krushimitra.service.WeatherIntegrationService;

@WebMvcTest(controllers = {
		WeatherController.class,
		WeatherApiController.class,
		MarketPriceController.class,
		MarketPriceApiController.class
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
class WeatherAndMarketSecurityWebTest {

	@Autowired private MockMvc mockMvc;

	@MockitoBean private WeatherIntegrationService weatherIntegrationService;
	@MockitoBean private MarketPriceIntegrationService marketPriceIntegrationService;
	@MockitoBean private TenantResolverService tenantResolverService;
	@MockitoBean private CustomUserDetailsService customUserDetailsService;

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

		when(weatherIntegrationService.getFarmerWeather(anyLong(), any(), any(), any(), any(), anyBoolean()))
				.thenReturn(new WeatherDashboardDto("Karnataka", "Mandya", false, false,
						"Disabled", null, "UNAVAILABLE", null, List.of(), List.of()));
		when(marketPriceIntegrationService.searchMarketPrices(
				anyString(), anyString(), any(), anyString(), any(), anyInt(), anyInt()))
				.thenReturn(Page.empty());
		when(marketPriceIntegrationService.getFilterOptions(anyString(), anyString()))
				.thenReturn(new MarketPriceFilterOptionsDto(List.of(), List.of(), List.of(), List.of()));
		when(marketPriceIntegrationService.compareMarketsForCommodity(anyString(), anyString()))
				.thenReturn(List.of());
		when(marketPriceIntegrationService.getPriceHistory(anyString(), anyString(), anyInt()))
				.thenReturn(List.of());
		when(weatherIntegrationService.getWeatherHistory(anyLong(), any(), any()))
				.thenReturn(List.of());

		farmerPrincipal = createPrincipal(10L, RoleName.ROLE_FARMER);
		advisorPrincipal = createPrincipal(20L, RoleName.ROLE_ADVISOR);
		adminPrincipal = createPrincipal(30L, RoleName.ROLE_ADMIN);
	}

	@Test
	void farmerCanAccessWeatherAndMarketPagesAndValidatesCoordinates() throws Exception {
		mockMvc.perform(get("/farmer/weather").with(user(farmerPrincipal))).andExpect(status().isOk());
		mockMvc.perform(get("/farmer/market-prices").with(user(farmerPrincipal))).andExpect(status().isOk());
		mockMvc.perform(get("/api/farmer/weather").with(user(farmerPrincipal))).andExpect(status().isOk());
		mockMvc.perform(get("/api/farmer/weather/history").with(user(farmerPrincipal))).andExpect(status().isOk());
		mockMvc.perform(get("/api/farmer/market-prices").with(user(farmerPrincipal))).andExpect(status().isOk());
		mockMvc.perform(get("/api/farmer/market-prices/history").with(user(farmerPrincipal))).andExpect(status().isOk());

		mockMvc.perform(get("/api/farmer/weather").param("lat", "200").with(user(farmerPrincipal)))
				.andExpect(status().isBadRequest());
	}

	@Test
	void advisorCannotAccessFarmerWeatherOrMarketRoutesAndFarmerCannotTriggerSync() throws Exception {
		mockMvc.perform(get("/farmer/weather").with(user(advisorPrincipal))).andExpect(status().isForbidden());
		mockMvc.perform(get("/farmer/market-prices").with(user(advisorPrincipal))).andExpect(status().isForbidden());
		mockMvc.perform(post("/api/farmer/market-prices/sync").with(user(farmerPrincipal)))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/farmer/market-prices/sync").with(user(farmerPrincipal)).with(csrf()))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/api/admin/market-prices/sync").with(user(farmerPrincipal)))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/admin/market-prices/sync").with(user(farmerPrincipal)).with(csrf()))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/api/admin/market-prices/sync").with(user(advisorPrincipal)))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/api/admin/market-prices/sync"))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/farmer/weather").with(user(adminPrincipal))).andExpect(status().isForbidden());
		mockMvc.perform(get("/api/farmer/market-prices").with(user(adminPrincipal))).andExpect(status().isForbidden());
		mockMvc.perform(get("/farmer/market-prices").with(user(adminPrincipal))).andExpect(status().isForbidden());
		verify(marketPriceIntegrationService, never()).syncMarketPrices(any(), any());
	}

	@Test
	void authorizedAdminCanTriggerMarketSyncAndFarmerRetainsMarketViewingAccess() throws Exception {
		when(marketPriceIntegrationService.syncMarketPrices("Karnataka", "Ragi")).thenReturn(12);
		when(marketPriceIntegrationService.syncMarketPrices("Karnataka", null)).thenReturn(24);

		mockMvc.perform(post("/api/admin/market-prices/sync")
						.param("state", "Karnataka")
						.param("commodity", "Ragi")
						.with(user(adminPrincipal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data").value(12));

		mockMvc.perform(post("/admin/market-prices/sync")
						.param("state", "Karnataka")
						.with(user(adminPrincipal))
						.with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/admin/dashboard#agri-section"));

		// Deprecated farmer sync path remains denied even to admins
		mockMvc.perform(post("/api/farmer/market-prices/sync").with(user(adminPrincipal)))
				.andExpect(status().isForbidden());

		// Farmer viewing endpoints remain accessible to farmers
		mockMvc.perform(get("/api/farmer/market-prices/compare").param("commodity", "Ragi").with(user(farmerPrincipal)))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/farmer/market-prices/filters").with(user(farmerPrincipal)))
				.andExpect(status().isOk());
	}

	private CustomUserPrincipal createPrincipal(Long id, RoleName roleName) {
		User user = new User();
		user.setId(id);
		user.setTenantId(1L);
		user.setFullName("Test User");
		user.setStatus(UserStatus.ACTIVE);
		user.setEmailVerified(true);
		user.setMobileVerified(true);
		Role role = new Role();
		role.setName(roleName);
		user.setRoles(Set.of(role));
		return new CustomUserPrincipal(user, true);
	}
}
