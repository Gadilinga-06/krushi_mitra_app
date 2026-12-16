package com.krushimitra.security;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.krushimitra.config.AppProperties;
import com.krushimitra.constants.RoleName;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.controller.AuthApiController;
import com.krushimitra.controller.FarmerApiController;
import com.krushimitra.controller.HomeController;
import com.krushimitra.entity.Role;
import com.krushimitra.entity.Tenant;
import com.krushimitra.entity.User;
import com.krushimitra.exception.GlobalExceptionHandler;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.exception.TenantIsolationException;
import com.krushimitra.multitenancy.TenantContext;
import com.krushimitra.multitenancy.TenantResolverService;
import com.krushimitra.service.AuthService;
import com.krushimitra.service.FarmerDashboardService;
import com.krushimitra.service.TenantSubscriptionService;

@WebMvcTest(controllers = {
		HomeController.class,
		AuthApiController.class,
		FarmerApiController.class
})
@Import({
		SecurityConfig.class,
		JwtTokenProvider.class,
		JwtAuthenticationFilter.class,
		AuthenticatedTenantSyncFilter.class,
		RoleBasedAuthSuccessHandler.class,
		TenantContextFilter.class,
		GlobalExceptionHandler.class
})
@EnableConfigurationProperties(AppProperties.class)
class TenantFilterSecurityTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JwtTokenProvider jwtTokenProvider;

	@MockitoBean
	private TenantResolverService tenantResolverService;

	@MockitoBean
	private CustomUserDetailsService customUserDetailsService;

	@MockitoBean
	private AuthService authService;

	@MockitoBean
	private TenantSubscriptionService tenantSubscriptionService;

	@MockitoBean
	private FarmerDashboardService farmerDashboardService;

	private Tenant activeTenant;
	private CustomUserPrincipal farmerPrincipal;

	@BeforeEach
	void setUp() {
		activeTenant = new Tenant();
		activeTenant.setId(1L);
		activeTenant.setCode("DEFAULT_PLATFORM");
		activeTenant.setStatus(TenantStatus.ACTIVE);

		farmerPrincipal = buildPrincipal(10L, 1L, UserStatus.ACTIVE, null);
		when(tenantResolverService.resolveActiveTenantByCodeOrDefault(null)).thenReturn(activeTenant);
		when(tenantResolverService.resolveActiveTenantByCodeOrDefault("")).thenReturn(activeTenant);
		when(tenantResolverService.resolveActiveTenantByCodeOrDefault("DEFAULT_PLATFORM")).thenReturn(activeTenant);
		when(tenantResolverService.resolveActiveTenantById(1L)).thenReturn(activeTenant);
	}

	@AfterEach
	void tearDown() {
		TenantContext.clear();
	}

	@Test
	void unknownAndSuspendedTenantHeadersReturnStructured403AndNeverLeakExceptions() throws Exception {
		when(tenantResolverService.resolveActiveTenantByCodeOrDefault("UNKNOWN_FPO"))
				.thenThrow(new ResourceNotFoundException("Organization tenant not found: UNKNOWN_FPO"));
		when(tenantResolverService.resolveActiveTenantByCodeOrDefault("SUSPENDED_FPO"))
				.thenThrow(new TenantIsolationException("This organization tenant is currently SUSPENDED."));

		mockMvc.perform(get("/api/farmer/dashboard")
						.header("X-Tenant-Code", "UNKNOWN_FPO"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.status").value(403))
				.andExpect(jsonPath("$.error").value("Forbidden"))
				.andExpect(jsonPath("$.message").value("Organization tenant is unavailable or inactive."))
				.andExpect(content().string(not(containsString("UNKNOWN_FPO"))))
				.andExpect(content().string(not(containsString("Exception"))));
		assertNull(TenantContext.getTenantId());

		mockMvc.perform(get("/api/health")
						.header("X-Tenant-Code", "SUSPENDED_FPO"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.status").value(403))
				.andExpect(jsonPath("$.message").value("Organization tenant is unavailable or inactive."));
		assertNull(TenantContext.getTenantId());

		mockMvc.perform(get("/").param("tenantCode", "SUSPENDED_FPO"))
				.andExpect(status().isForbidden())
				.andExpect(content().string(containsString("403 Forbidden")))
				.andExpect(content().string(not(containsString("TenantIsolationException"))));
		assertNull(TenantContext.getTenantId());
	}

	@Test
	void jwtForSuspendedOrMissingTenantOrDeletedUserReturnsStructured403Or401AndCleansTenantContext() throws Exception {
		CustomUserPrincipal tenant2User = buildPrincipal(55L, 2L, UserStatus.ACTIVE, null);
		String suspendedTenantJwt = jwtTokenProvider.generateToken(tenant2User);
		when(tenantResolverService.resolveActiveTenantById(2L))
				.thenThrow(new TenantIsolationException("This organization tenant is currently SUSPENDED."));

		mockMvc.perform(get("/api/auth/me")
						.header("Authorization", "Bearer " + suspendedTenantJwt))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.status").value(403))
				.andExpect(jsonPath("$.message").value("Organization tenant is unavailable or inactive."));
		assertNull(TenantContext.getTenantId());

		CustomUserPrincipal tenant99User = buildPrincipal(99L, 99L, UserStatus.ACTIVE, null);
		String missingTenantJwt = jwtTokenProvider.generateToken(tenant99User);
		when(tenantResolverService.resolveActiveTenantById(99L))
				.thenThrow(new ResourceNotFoundException("Organization tenant not found."));

		mockMvc.perform(get("/api/auth/me")
						.header("Authorization", "Bearer " + missingTenantJwt))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.status").value(401));
		assertNull(TenantContext.getTenantId());

		String deletedUserJwt = jwtTokenProvider.generateToken(farmerPrincipal);
		when(customUserDetailsService.loadUserByIdAndTenant(10L, 1L))
				.thenThrow(new UsernameNotFoundException("User not found in active tenant."));

		mockMvc.perform(get("/api/auth/me")
						.header("Authorization", "Bearer " + deletedUserJwt))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.status").value(401));
		assertNull(TenantContext.getTenantId());

		CustomUserPrincipal lockedPrincipal = buildPrincipal(11L, 1L, UserStatus.ACTIVE,
				Instant.now().plus(10, ChronoUnit.MINUTES));
		String lockedJwt = jwtTokenProvider.generateToken(lockedPrincipal);
		when(customUserDetailsService.loadUserByIdAndTenant(11L, 1L)).thenReturn(lockedPrincipal);

		mockMvc.perform(get("/api/auth/me")
						.header("Authorization", "Bearer " + lockedJwt))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.status").value(403));
		assertNull(TenantContext.getTenantId());

		mockMvc.perform(get("/api/auth/me")
						.header("Authorization", "Bearer   "))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.success").value(false))
				.andExpect(jsonPath("$.status").value(401));
		assertNull(TenantContext.getTenantId());
	}

	@Test
	void apiLoginFailuresReturnUniform401WithoutEnumeratingAccountOrLockState() throws Exception {
		when(authService.loginWithEmailAndPassword(any()))
				.thenThrow(new BadCredentialsException("Bad credentials"))
				.thenThrow(new LockedException("User account is locked"));

		String body = """
				{
				  "email": "9876543210",
				  "password": "wrong-password"
				}
				""";

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.message").value("Invalid credentials."));

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.message").value("Invalid credentials."));
		assertNull(TenantContext.getTenantId());
	}

	private CustomUserPrincipal buildPrincipal(Long id, Long tenantId, UserStatus status, Instant lockedUntil) {
		User user = new User();
		user.setId(id);
		user.setTenantId(tenantId);
		user.setFullName("Test Farmer");
		user.setMobileNumber("+919876543210");
		user.setStatus(status);
		user.setLockedUntil(lockedUntil);
		user.setEmailVerified(true);
		user.setMobileVerified(true);
		Role role = new Role();
		role.setName(RoleName.ROLE_FARMER);
		user.setRoles(Set.of(role));
		return new CustomUserPrincipal(user, true);
	}
}
