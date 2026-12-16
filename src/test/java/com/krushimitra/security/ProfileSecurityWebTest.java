package com.krushimitra.security;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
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
import com.krushimitra.constants.ApprovalStatus;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.controller.ProfileApiController;
import com.krushimitra.controller.ProfileController;
import com.krushimitra.dto.AdvisorProfileDto;
import com.krushimitra.dto.FarmerProfileDto;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.Tenant;
import com.krushimitra.entity.User;
import com.krushimitra.multitenancy.TenantResolverService;
import com.krushimitra.service.ProfileService;

@WebMvcTest(controllers = { ProfileController.class, ProfileApiController.class })
@Import({
		SecurityConfig.class,
		JwtTokenProvider.class,
		JwtAuthenticationFilter.class,
		AuthenticatedTenantSyncFilter.class,
		RoleBasedAuthSuccessHandler.class,
		TenantContextFilter.class
})
@EnableConfigurationProperties(AppProperties.class)
class ProfileSecurityWebTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean private TenantResolverService tenantResolverService;
	@MockitoBean private CustomUserDetailsService customUserDetailsService;
	@MockitoBean private ProfileService profileService;

	private CustomUserPrincipal farmerPrincipal;
	private CustomUserPrincipal advisorPrincipal;

	@BeforeEach
	void setUp() {
		Tenant defaultTenant = new Tenant();
		defaultTenant.setId(1L);
		defaultTenant.setCode("DEFAULT_PLATFORM");
		defaultTenant.setStatus(TenantStatus.ACTIVE);
		when(tenantResolverService.resolveActiveTenantByCodeOrDefault(any())).thenReturn(defaultTenant);

		FarmerProfileDto farmerDto = new FarmerProfileDto(
				10L, "Ramesh", "+919876543210", "ramesh@example.in", "kn",
				"Maddur", "Maddur", "Mandya", "Karnataka", "571428",
				new BigDecimal("3.0"), "SMALL", "OWNER", "Crop Cultivation", "Ragi",
				"OBC", "1L_TO_3L", 8, "Red Loam", true, true, true, false, false);
		AdvisorProfileDto advisorDto = new AdvisorProfileDto(
				20L, "Dr. Asha", "asha@example.in", "+919988776655", "en",
				"PhD Agronomy", "Crop Protection", 10, "REG-12", "Bengaluru",
				"Karnataka", "Kannada,English", "Bio", ApprovalStatus.APPROVED, true, "9AM-5PM");

		when(profileService.getFarmerProfile(anyLong())).thenReturn(farmerDto);
		when(profileService.updateFarmerProfile(anyLong(), any())).thenReturn(farmerDto);
		when(profileService.getAdvisorProfile(anyLong())).thenReturn(advisorDto);
		when(profileService.updateAdvisorProfile(anyLong(), any())).thenReturn(advisorDto);

		farmerPrincipal = buildPrincipal(10L, RoleName.ROLE_FARMER);
		advisorPrincipal = buildPrincipal(20L, RoleName.ROLE_ADVISOR);
	}

	@Test
	void enforcesRoleIsolationAndCsrfOnFarmerAndAdvisorProfiles() throws Exception {
		mockMvc.perform(get("/farmer/profile"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/login"));

		mockMvc.perform(get("/farmer/profile").with(user(advisorPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/advisor/profile").with(user(farmerPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/farmer/profile").with(user(farmerPrincipal)))
				.andExpect(status().isOk());

		mockMvc.perform(get("/advisor/profile").with(user(advisorPrincipal)))
				.andExpect(status().isOk());

		mockMvc.perform(post("/farmer/profile")
						.param("fullName", "Ramesh")
						.param("district", "Mandya")
						.param("state", "Karnataka")
						.with(user(farmerPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/farmer/profile")
						.param("fullName", "Ramesh")
						.param("district", "Mandya")
						.param("state", "Karnataka")
						.with(user(farmerPrincipal))
						.with(csrf()))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/farmer/profile"));

		mockMvc.perform(get("/api/farmer/profile").with(user(advisorPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/advisor/profile").with(user(farmerPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(put("/api/farmer/profile")
						.with(user(farmerPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"fullName\":\"Ramesh\",\"district\":\"Mandya\",\"state\":\"Karnataka\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true));

		mockMvc.perform(put("/api/advisor/profile")
						.with(user(advisorPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"fullName\":\"Dr. Asha\",\"qualification\":\"PhD\",\"specialization\":\"Soil\",\"experienceYears\":10,\"state\":\"Karnataka\"}"))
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
