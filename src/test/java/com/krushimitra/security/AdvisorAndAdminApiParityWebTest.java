package com.krushimitra.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.krushimitra.config.AppProperties;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.controller.AdminApiController;
import com.krushimitra.controller.AdvisorApiController;
import com.krushimitra.dto.AdminAnnouncementDto;
import com.krushimitra.dto.AdminCropDto;
import com.krushimitra.dto.AdvisorArticleDto;
import com.krushimitra.dto.CommodityDto;
import com.krushimitra.dto.DiseaseReviewDto;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.Tenant;
import com.krushimitra.entity.User;
import com.krushimitra.multitenancy.TenantResolverService;
import com.krushimitra.service.AdminDashboardService;
import com.krushimitra.service.AdvisorDashboardService;
import com.krushimitra.service.AdvisorManagementService;
import com.krushimitra.service.DiseaseIdentificationService;
import com.krushimitra.service.DiseaseIdentificationService.AuthorizedImage;
import com.krushimitra.service.TenantSubscriptionService;
import com.krushimitra.service.WeatherIntegrationService;

@WebMvcTest(controllers = { AdvisorApiController.class, AdminApiController.class })
@Import({
		SecurityConfig.class,
		JwtTokenProvider.class,
		JwtAuthenticationFilter.class,
		AuthenticatedTenantSyncFilter.class,
		RoleBasedAuthSuccessHandler.class,
		TenantContextFilter.class
})
@EnableConfigurationProperties(AppProperties.class)
class AdvisorAndAdminApiParityWebTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean private TenantResolverService tenantResolverService;
	@MockitoBean private CustomUserDetailsService customUserDetailsService;
	@MockitoBean private AdvisorDashboardService advisorDashboardService;
	@MockitoBean private DiseaseIdentificationService diseaseIdentificationService;
	@MockitoBean private AdvisorManagementService advisorManagementService;
	@MockitoBean private AdminDashboardService adminDashboardService;
	@MockitoBean private TenantSubscriptionService tenantSubscriptionService;
	@MockitoBean private WeatherIntegrationService weatherIntegrationService;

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

		farmerPrincipal = buildPrincipal(10L, RoleName.ROLE_FARMER);
		advisorPrincipal = buildPrincipal(20L, RoleName.ROLE_ADVISOR);
		adminPrincipal = buildPrincipal(30L, RoleName.ROLE_ADMIN);
	}

	@Test
	void advisorApiEndpointsWorkAndEnforceRoleIsolation() throws Exception {
		when(advisorDashboardService.getDiseaseRecordsForReview(anyInt(), anyInt())).thenReturn(
				new PageImpl<>(List.of(new DiseaseReviewDto(
						1L, "Ramesh", "Ragi", "Leaf Blast", new BigDecimal("0.88"), "PLANT_ID",
						"Spots", null, null, "PENDING_REVIEW", true, false, true, Instant.now()))));
		when(advisorDashboardService.addDiseaseGuidance(anyLong(), anyLong(), any())).thenReturn(
				new DiseaseReviewDto(
						1L, "Ramesh", "Ragi", "Leaf Blast", new BigDecimal("0.88"), "PLANT_ID",
						"Spots", "Spray copper", "Apply safely", "REVIEWED", true, false, true, Instant.now()));
		when(advisorDashboardService.getMyArticles(anyLong(), anyInt(), anyInt())).thenReturn(
				new PageImpl<>(List.of(new AdvisorArticleDto(
						2L, "Kharif Ragi Care", "Agronomy", "kn", "Summary", "Content", true, Instant.now()))));
		when(advisorDashboardService.publishArticle(anyLong(), any())).thenReturn(
				new AdvisorArticleDto(
						3L, "Drip Irrigation", "Water", "en", "Summary", "Body", true, Instant.now()));
		when(advisorDashboardService.getAssignedFarmers(anyLong())).thenReturn(List.of());
		when(diseaseIdentificationService.loadAuthorizedImageForAdvisor(20L, 1L))
				.thenReturn(new AuthorizedImage(new byte[] { 1, 2, 3 }, "image/jpeg"));

		mockMvc.perform(get("/api/advisor/diseases"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/api/advisor/diseases").with(user(farmerPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/advisor/diseases").with(user(advisorPrincipal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content[0].cropName").value("Ragi"));

		mockMvc.perform(post("/api/advisor/diseases/1/guidance")
						.with(user(advisorPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"advisorNotes\":\"Spray copper\",\"finalGuidance\":\"Apply safely\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("REVIEWED"));

		mockMvc.perform(get("/api/advisor/disease-images/1").with(user(advisorPrincipal)))
				.andExpect(status().isOk())
				.andExpect(header().string("X-Content-Type-Options", "nosniff"));

		mockMvc.perform(get("/api/advisor/articles").with(user(advisorPrincipal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content[0].title").value("Kharif Ragi Care"));

		mockMvc.perform(post("/api/advisor/articles")
						.with(user(advisorPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"title\":\"Drip Irrigation\",\"category\":\"Water\",\"languageCode\":\"en\",\"content\":\"Body\"}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.title").value("Drip Irrigation"));

		mockMvc.perform(post("/api/advisor/availability")
						.with(user(advisorPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"availableForConsultation\":true,\"availabilityNote\":\"9AM-5PM\"}"))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/advisor/farmers").with(user(advisorPrincipal)))
				.andExpect(status().isOk());
	}

	@Test
	void adminApiParityEndpointsWorkAndEnforceRoleIsolation() throws Exception {
		when(adminDashboardService.getCrops(anyInt(), anyInt())).thenReturn(
				new PageImpl<>(List.of(new AdminCropDto(1L, "Ragi", "ರಾಗಿ", "Millet", "Kharif", 115, true))));
		when(adminDashboardService.createCrop(any(), anyLong())).thenReturn(
				new AdminCropDto(2L, "Maize", "ಮೆಕ್ಕೆ ಜೋಳ", "Cereal", "Kharif", 105, true));
		when(adminDashboardService.getCommodities()).thenReturn(
				List.of(new CommodityDto(1L, "Onion", "ಈರುಳ್ಳಿ", "Vegetable", "Quintal", true)));
		when(adminDashboardService.createCommodity(any(), anyLong())).thenReturn(
				new CommodityDto(2L, "Chilli", "ಮೆಣಸಿನಕಾಯಿ", "Spice", "Quintal", true));
		when(adminDashboardService.getAnnouncements(anyInt(), anyInt())).thenReturn(
				new PageImpl<>(List.of(new AdminAnnouncementDto(1L, "Alert", null, "HIGH", true, Instant.now()))));
		when(adminDashboardService.createAnnouncement(any(), anyLong())).thenReturn(
				new AdminAnnouncementDto(2L, "Monsoon Update", null, "NORMAL", true, Instant.now()));
		when(weatherIntegrationService.isAnyProviderEnabled()).thenReturn(true);
		when(weatherIntegrationService.syncLocation(any(), any(), any(), any())).thenReturn(1);
		when(tenantSubscriptionService.processSubscriptionLifecycle()).thenReturn(2);

		mockMvc.perform(get("/api/admin/crops").with(user(advisorPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/admin/crops").with(user(adminPrincipal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.content[0].nameEn").value("Ragi"));

		mockMvc.perform(post("/api/admin/crops")
						.with(user(adminPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"nameEn\":\"Maize\",\"category\":\"Cereal\",\"season\":\"Kharif\",\"durationDays\":105}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.nameEn").value("Maize"));

		mockMvc.perform(get("/api/admin/commodities").with(user(adminPrincipal)))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/admin/commodities")
						.with(user(adminPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"nameEn\":\"Chilli\",\"category\":\"Spice\",\"unit\":\"Quintal\"}"))
				.andExpect(status().isCreated());

		mockMvc.perform(get("/api/admin/announcements").with(user(adminPrincipal)))
				.andExpect(status().isOk());

		mockMvc.perform(post("/api/admin/announcements")
						.with(user(adminPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"titleEn\":\"Monsoon Update\",\"bodyEn\":\"Normal rains\",\"priority\":\"NORMAL\"}"))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/admin/weather/sync")
						.param("state", "Karnataka")
						.param("district", "Mandya")
						.with(user(adminPrincipal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.syncedCount").value(1));

		mockMvc.perform(post("/api/admin/subscriptions/lifecycle-check").with(user(adminPrincipal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.processedCount").value(2));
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
