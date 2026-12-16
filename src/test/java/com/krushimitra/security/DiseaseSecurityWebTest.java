package com.krushimitra.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.krushimitra.config.AppProperties;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.controller.DiseaseApiController;
import com.krushimitra.controller.DiseaseController;
import com.krushimitra.dto.AiProviderSettingsDto;
import com.krushimitra.dto.DiseaseIdentificationResultDto;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.Tenant;
import com.krushimitra.entity.User;
import com.krushimitra.multitenancy.TenantResolverService;
import com.krushimitra.service.CropManagementService;
import com.krushimitra.service.DiseaseIdentificationService;
import com.krushimitra.service.DiseaseIdentificationService.AuthorizedImage;
import com.krushimitra.service.FarmManagementService;

@WebMvcTest(controllers = { DiseaseController.class, DiseaseApiController.class })
@Import({
		SecurityConfig.class,
		JwtTokenProvider.class,
		JwtAuthenticationFilter.class,
		AuthenticatedTenantSyncFilter.class,
		RoleBasedAuthSuccessHandler.class,
		TenantContextFilter.class
})
@EnableConfigurationProperties(AppProperties.class)
class DiseaseSecurityWebTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean private TenantResolverService tenantResolverService;
	@MockitoBean private CustomUserDetailsService customUserDetailsService;
	@MockitoBean private DiseaseIdentificationService diseaseIdentificationService;
	@MockitoBean private FarmManagementService farmManagementService;
	@MockitoBean private CropManagementService cropManagementService;

	private CustomUserPrincipal farmerPrincipal;
	private CustomUserPrincipal advisorPrincipal;

	@BeforeEach
	void setUp() {
		Tenant tenant = new Tenant();
		tenant.setId(1L);
		tenant.setCode("DEFAULT_PLATFORM");
		tenant.setStatus(TenantStatus.ACTIVE);
		when(tenantResolverService.resolveActiveTenantByCodeOrDefault(any())).thenReturn(tenant);
		when(tenantResolverService.resolveActiveTenantById(1L)).thenReturn(tenant);

		when(cropManagementService.getActiveCropCatalogue()).thenReturn(List.of());
		when(farmManagementService.getFarmerFarms(anyLong(), anyBoolean())).thenReturn(List.of());
		when(diseaseIdentificationService.getFarmerDiseaseHistory(anyLong())).thenReturn(List.of());
		when(diseaseIdentificationService.getActiveDiseaseCatalogue()).thenReturn(List.of());
		when(diseaseIdentificationService.getAiProviderSettings())
				.thenReturn(new AiProviderSettingsDto("NONE", false, new BigDecimal("0.55"), false, false));

		farmerPrincipal = createPrincipal(10L, 1L, "Ramesh", RoleName.ROLE_FARMER);
		advisorPrincipal = createPrincipal(20L, 1L, "Dr. Kavitha", RoleName.ROLE_ADVISOR);
	}

	@Test
	void unauthenticatedUsersCannotAccessDiseasePagesOrApi() throws Exception {
		mockMvc.perform(get("/farmer/diseases"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/login"));

		mockMvc.perform(get("/api/farmer/diseases"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void nonFarmerRolesAreBlockedFromFarmerDiseaseRoutesAndPrivateImages() throws Exception {
		mockMvc.perform(get("/farmer/diseases").with(user(advisorPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/farmer/disease-images/1").with(user(advisorPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/farmer/diseases/catalogue").with(user(advisorPrincipal)))
				.andExpect(status().isForbidden());
	}

	@Test
	void authenticatedFarmerCanViewDiseaseUiAndPrivateImageWithNoStoreHeader() throws Exception {
		when(diseaseIdentificationService.loadAuthorizedImageForFarmer(10L, 42L))
				.thenReturn(new AuthorizedImage(new byte[] { 1, 2, 3 }, "image/jpeg"));

		mockMvc.perform(get("/farmer/diseases").with(user(farmerPrincipal)))
				.andExpect(status().isOk());

		mockMvc.perform(get("/farmer/disease-images/42").with(user(farmerPrincipal)))
				.andExpect(status().isOk())
				.andExpect(header().string("Cache-Control", "no-store, private"))
				.andExpect(header().string("X-Content-Type-Options", "nosniff"));
	}

	@Test
	void postIdentificationRequiresCsrfAndRedirectsToResultDetail() throws Exception {
		MockMultipartFile file = new MockMultipartFile("image", "leaf.jpg", "image/jpeg", new byte[] { 1, 2, 3 });
		DiseaseIdentificationResultDto dto = new DiseaseIdentificationResultDto(
				88L, "Rice", null, null, null, "Pending", null,
				null, null, "OK", List.of(), "spots", "causes", "prevent",
				"manage", "treat", "safety", "ICAR", "disclaimer", true,
				"NONE", "N/A", "PENDING_ADVISOR_REVIEW", null, null, true, false,
				Instant.now(), null, "/farmer/disease-images/88");
		when(diseaseIdentificationService.submitForIdentification(anyLong(), any(), any())).thenReturn(dto);

		mockMvc.perform(multipart("/farmer/diseases/identify").file(file).with(user(farmerPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(multipart("/farmer/diseases/identify").file(file).with(user(farmerPrincipal)).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/farmer/diseases/88"));

		mockMvc.perform(post("/farmer/diseases/88/request-review").with(user(farmerPrincipal)).with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/farmer/diseases/88"));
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
