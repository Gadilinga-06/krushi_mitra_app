package com.krushimitra.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
import com.krushimitra.dto.CropCatalogItemDto;
import com.krushimitra.dto.CropCycleDetailDto;
import com.krushimitra.dto.CropRecommendationDto;
import com.krushimitra.dto.CropRecommendationResponseDto;
import com.krushimitra.dto.FarmCropReportDto;
import com.krushimitra.entity.Farm;
import com.krushimitra.entity.FarmField;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.Tenant;
import com.krushimitra.entity.User;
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
import com.krushimitra.service.CropManagementService;
import com.krushimitra.service.CropRecommendationService;
import com.krushimitra.service.FarmManagementService;

@WebMvcTest(controllers = { FarmCropController.class, FarmCropApiController.class })
@Import({
		SecurityConfig.class,
		JwtTokenProvider.class,
		JwtAuthenticationFilter.class,
		AuthenticatedTenantSyncFilter.class,
		RoleBasedAuthSuccessHandler.class,
		TenantContextFilter.class
})
@EnableConfigurationProperties(AppProperties.class)
class FarmCropSecurityWebTest {

	@Autowired private MockMvc mockMvc;

	@MockitoBean private FarmManagementService farmManagementService;
	@MockitoBean private CropManagementService cropManagementService;
	@MockitoBean private CropRecommendationService cropRecommendationService;
	@MockitoBean private FarmFieldRepository farmFieldRepository;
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

		when(farmManagementService.getFarmerFarms(anyLong(), anyBoolean())).thenReturn(List.of());
		when(cropManagementService.getActiveCropCatalogue()).thenReturn(List.of());
		when(cropManagementService.getCropCyclesForFarmer(anyLong())).thenReturn(List.of());
		when(cropManagementService.getFarmAndCropReports(anyLong())).thenReturn(
				new FarmCropReportDto(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, List.of(), List.of(), List.of()));
		when(cropRecommendationService.getRecommendations(anyLong(), any(), any(), any())).thenReturn(
				new CropRecommendationResponseDto(
						"Kharif", "Red Loam", true, "Mandya, Karnataka", new BigDecimal("28.0"),
						List.of(new CropRecommendationDto(
								1L, "Ragi (Finger Millet)", "ರಾಗಿ", "Millet", "Kharif", 115,
								"Low to Medium", "Red Loam", 20, 34, 100, "HIGH",
								List.of("Matches Red Loam soil"), "NPK", "Rainfed"))));
		when(farmFieldRepository.findAllByTenantIdAndFarmFarmerIdAndArchivedFalseOrderByNameAsc(anyLong(), anyLong()))
				.thenReturn(List.of());

		farmerPrincipal = createPrincipal(10L, RoleName.ROLE_FARMER);
		advisorPrincipal = createPrincipal(20L, RoleName.ROLE_ADVISOR);
		adminPrincipal = createPrincipal(30L, RoleName.ROLE_ADMIN);
	}

	@Test
	void farmerCanAccessFarmCropAndReportPages() throws Exception {
		mockMvc.perform(get("/farmer/farms").with(user(farmerPrincipal))).andExpect(status().isOk());
		mockMvc.perform(get("/farmer/crops").with(user(farmerPrincipal))).andExpect(status().isOk());
		mockMvc.perform(get("/farmer/reports").with(user(farmerPrincipal))).andExpect(status().isOk());
		mockMvc.perform(get("/api/farmer/farms").with(user(farmerPrincipal))).andExpect(status().isOk());
		mockMvc.perform(get("/api/farmer/crops/recommendations").with(user(farmerPrincipal))).andExpect(status().isOk());
		mockMvc.perform(get("/api/farmer/reports").with(user(farmerPrincipal))).andExpect(status().isOk());
	}

	@Test
	void cropsPageRendersNonEmptyFieldsCatalogueAndCyclesCleanly() throws Exception {
		Farm farm = new Farm();
		farm.setId(1L);
		farm.setTenantId(1L);
		farm.setName("moka");

		FarmField field = new FarmField();
		field.setId(1L);
		field.setTenantId(1L);
		field.setFarm(farm);
		field.setName("Main Field");

		var crop = new CropCatalogItemDto(
				1L, "Ragi (Finger Millet)", "ರಾಗಿ", "Millets", "Kharif", 115,
				"Red Loam", "Medium", 18, 35, "Drought-tolerant staple millet",
				"NPK", "Rainfed", "General Agronomic Reference"
		);
		var cycle = new CropCycleDetailDto(
				1L, 1L, "moka", 1L, "Main Field", 1L, "Chilli (Dry & Green)", null,
				"Kharif", LocalDate.of(2026, 12, 6), LocalDate.of(2027, 5, 5), null,
				"Byadagi", null, "KG", null, null, "QUINTAL", "GROWING", null,
				List.of(), BigDecimal.ZERO, BigDecimal.ZERO
		);

		when(farmFieldRepository.findAllByTenantIdAndFarmFarmerIdAndArchivedFalseOrderByNameAsc(1L, 10L))
				.thenReturn(List.of(field));
		when(cropManagementService.getActiveCropCatalogue()).thenReturn(List.of(crop));
		when(cropManagementService.getCropCyclesForFarmer(10L)).thenReturn(List.of(cycle));

		mockMvc.perform(get("/farmer/crops").with(user(farmerPrincipal)))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("moka - Main Field")))
				.andExpect(content().string(containsString("Ragi (Finger Millet)")))
				.andExpect(content().string(containsString("Chilli (Dry &amp; Green)")))
				.andExpect(content().string(containsString("name=\"returnTo\" value=\"crops\"")))
				.andExpect(content().string(containsString("T00:00:00Z")));
	}

	@Test
	void advisorAndAdminAreBlockedFromPrivateFarmerFarmAndReportRoutes() throws Exception {
		mockMvc.perform(get("/farmer/farms").with(user(advisorPrincipal))).andExpect(status().isForbidden());
		mockMvc.perform(get("/farmer/reports").with(user(advisorPrincipal))).andExpect(status().isForbidden());
		mockMvc.perform(get("/api/farmer/farms").with(user(advisorPrincipal))).andExpect(status().isForbidden());
		mockMvc.perform(get("/farmer/farms").with(user(adminPrincipal))).andExpect(status().isForbidden());
	}

	@Test
	void invalidCycleApiPayloadReturnsBadRequest() throws Exception {
		mockMvc.perform(post("/api/farmer/cycles")
				.with(user(farmerPrincipal))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{}"))
				.andExpect(status().isBadRequest());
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
