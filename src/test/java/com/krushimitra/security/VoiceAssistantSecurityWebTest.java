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

import java.time.Instant;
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
import com.krushimitra.constants.VoiceIntent;
import com.krushimitra.controller.VoiceAssistantApiController;
import com.krushimitra.controller.VoiceAssistantController;
import com.krushimitra.dto.VoiceAssistantResponseDto;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.Tenant;
import com.krushimitra.entity.User;
import com.krushimitra.multitenancy.TenantResolverService;
import com.krushimitra.service.VoiceAssistantService;

@WebMvcTest(controllers = { VoiceAssistantController.class, VoiceAssistantApiController.class })
@Import({
		SecurityConfig.class,
		JwtTokenProvider.class,
		JwtAuthenticationFilter.class,
		AuthenticatedTenantSyncFilter.class,
		RoleBasedAuthSuccessHandler.class,
		TenantContextFilter.class
})
@EnableConfigurationProperties(AppProperties.class)
class VoiceAssistantSecurityWebTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean private TenantResolverService tenantResolverService;
	@MockitoBean private CustomUserDetailsService customUserDetailsService;
	@MockitoBean private VoiceAssistantService voiceAssistantService;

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
		when(voiceAssistantService.isExternalLlmEnabled()).thenReturn(false);

		farmerPrincipal = createPrincipal(10L, 1L, "Ramesh", RoleName.ROLE_FARMER);
		advisorPrincipal = createPrincipal(20L, 1L, "Dr. Kavitha", RoleName.ROLE_ADVISOR);
	}

	@Test
	void unauthenticatedAndNonFarmerRequestsAreRejected() throws Exception {
		mockMvc.perform(get("/farmer/assistant"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/auth/login"));

		mockMvc.perform(post("/api/farmer/assistant/query")
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"queryText\":\"Show my farms\",\"languageCode\":\"en-IN\"}"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/farmer/assistant").with(user(advisorPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/farmer/assistant/query")
				.with(user(advisorPrincipal))
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"queryText\":\"Show my farms\",\"languageCode\":\"en-IN\"}"))
				.andExpect(status().isForbidden());
	}

	@Test
	void authenticatedFarmerAccessesAssistantPageAndRequiresCsrfOnMutations() throws Exception {
		var responseDto = new VoiceAssistantResponseDto(
				VoiceIntent.FARM_LIST, "kn-IN", "Show my farms",
				"You have 1 active farm.", List.of("Green Farm"),
				"AUTHENTICATED_FARMER_RECORD", "Krushi Mitra Farms", "/farmer/farms",
				false, null, null, null, null, false, false, Instant.now());
		when(voiceAssistantService.handleQuery(anyLong(), any())).thenReturn(responseDto);

		mockMvc.perform(get("/farmer/assistant").with(user(farmerPrincipal)))
				.andExpect(status().isOk());

		mockMvc.perform(post("/farmer/assistant/query")
				.with(user(farmerPrincipal))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"queryText\":\"Show my farms\",\"languageCode\":\"kn-IN\"}"))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/farmer/assistant/query")
				.with(user(farmerPrincipal))
				.with(csrf())
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"queryText\":\"Show my farms\",\"languageCode\":\"kn-IN\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.intent").value("FARM_LIST"));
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
