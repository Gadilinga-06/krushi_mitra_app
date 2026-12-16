package com.krushimitra.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.krushimitra.config.AppProperties;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.entity.Tenant;
import com.krushimitra.multitenancy.TenantResolverService;
import com.krushimitra.security.AuthenticatedTenantSyncFilter;
import com.krushimitra.security.CustomUserDetailsService;
import com.krushimitra.security.JwtAuthenticationFilter;
import com.krushimitra.security.JwtTokenProvider;
import com.krushimitra.security.RoleBasedAuthSuccessHandler;
import com.krushimitra.security.SecurityConfig;
import com.krushimitra.security.TenantContextFilter;

@WebMvcTest(controllers = { OpenApiDocsController.class, HomeController.class })
@Import({
		SecurityConfig.class,
		JwtTokenProvider.class,
		JwtAuthenticationFilter.class,
		AuthenticatedTenantSyncFilter.class,
		RoleBasedAuthSuccessHandler.class,
		TenantContextFilter.class
})
@EnableConfigurationProperties(AppProperties.class)
class OpenApiDocsControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean private TenantResolverService tenantResolverService;
	@MockitoBean private CustomUserDetailsService customUserDetailsService;

	@BeforeEach
	void setUp() {
		Tenant tenant = new Tenant();
		tenant.setId(1L);
		tenant.setCode("DEFAULT_PLATFORM");
		tenant.setStatus(TenantStatus.ACTIVE);
		when(tenantResolverService.resolveActiveTenantByCodeOrDefault(any())).thenReturn(tenant);
	}

	@Test
	void openApiSpecAndExplorerPageAreServedLive() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.openapi").value("3.0.3"))
				.andExpect(jsonPath("$.paths['/api/health'].get").exists());

		mockMvc.perform(get("/api-docs"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Krushi Mitra OpenAPI 3.0.3 Endpoints")));
	}
}
