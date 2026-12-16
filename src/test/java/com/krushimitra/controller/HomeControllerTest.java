package com.krushimitra.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.krushimitra.entity.Tenant;
import com.krushimitra.multitenancy.TenantResolverService;
import com.krushimitra.security.AuthenticatedTenantSyncFilter;
import com.krushimitra.security.CustomUserDetailsService;
import com.krushimitra.security.JwtAuthenticationFilter;
import com.krushimitra.security.JwtTokenProvider;
import com.krushimitra.security.RoleBasedAuthSuccessHandler;
import com.krushimitra.security.SecurityConfig;

@WebMvcTest(HomeController.class)
@Import({
		SecurityConfig.class,
		JwtAuthenticationFilter.class,
		AuthenticatedTenantSyncFilter.class,
		RoleBasedAuthSuccessHandler.class
})
class HomeControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private TenantResolverService tenantResolverService;

	@MockitoBean
	private JwtTokenProvider jwtTokenProvider;

	@MockitoBean
	private CustomUserDetailsService customUserDetailsService;

	@BeforeEach
	void setupTenant() {
		Tenant defaultTenant = new Tenant();
		defaultTenant.setId(1L);
		defaultTenant.setCode("DEFAULT_PLATFORM");
		when(tenantResolverService.resolveActiveTenantByCodeOrDefault(any())).thenReturn(defaultTenant);
	}

	@Test
	void homePageLoadsWithoutAuth() throws Exception {
		mockMvc.perform(get("/"))
				.andExpect(status().isOk())
				.andExpect(header().string("X-Content-Type-Options", "nosniff"))
				.andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"))
				.andExpect(header().string("Permissions-Policy", "geolocation=(self), microphone=(self), camera=(self)"));
	}

	@Test
	void healthApiReturnsUp() throws Exception {
		mockMvc.perform(get("/api/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.status").value("UP"));
	}

	@Test
	void pwaManifestAndServiceWorkerAndLoginMediaAssetsArePubliclyAccessible() throws Exception {
		mockMvc.perform(get("/manifest.webmanifest")).andExpect(status().isOk())
				.andExpect(content().string(containsString("icon-192.png")));
		mockMvc.perform(get("/sw.js")).andExpect(status().isOk())
				.andExpect(content().string(containsString("krushi-mitra-shell-v2")));
		mockMvc.perform(get("/offline.html")).andExpect(status().isOk());
		mockMvc.perform(get("/images/icon-192.png")).andExpect(status().isOk());
		mockMvc.perform(get("/images/icon-512.png")).andExpect(status().isOk());
		mockMvc.perform(get("/js/login-motion.js")).andExpect(status().isOk())
				.andExpect(content().string(containsString("prefers-reduced-motion")))
				.andExpect(content().string(containsString("km-video-fallback")));
		mockMvc.perform(get("/css/app.css")).andExpect(status().isOk())
				.andExpect(content().string(containsString("prefers-reduced-motion")))
				.andExpect(content().string(containsString("repeat(3, minmax(0, 1fr))")))
				.andExpect(content().string(containsString(".km-video-poster")));
		mockMvc.perform(get("/images/login-farm-sunrise.jpg")).andExpect(status().isOk());
		mockMvc.perform(get("/videos/README.txt")).andExpect(status().isOk());
		mockMvc.perform(get("/favicon.ico")).andExpect(status().isNoContent());
	}
}
