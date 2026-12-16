package com.krushimitra.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.krushimitra.config.AppProperties;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.dto.AuthTokenResponse;
import com.krushimitra.dto.UserSummaryDto;
import com.krushimitra.entity.Tenant;
import com.krushimitra.exception.GlobalExceptionHandler;
import com.krushimitra.multitenancy.TenantResolverService;
import com.krushimitra.security.AuthenticatedTenantSyncFilter;
import com.krushimitra.security.CustomUserDetailsService;
import com.krushimitra.security.JwtAuthenticationFilter;
import com.krushimitra.security.JwtTokenProvider;
import com.krushimitra.security.RoleBasedAuthSuccessHandler;
import com.krushimitra.security.SecurityConfig;
import com.krushimitra.security.TenantContextFilter;
import com.krushimitra.service.AuthService;
import com.krushimitra.service.TenantSubscriptionService;

@WebMvcTest(AuthApiController.class)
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
class AuthApiControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AuthService authService;

	@MockitoBean
	private TenantResolverService tenantResolverService;

	@MockitoBean
	private CustomUserDetailsService customUserDetailsService;

	@MockitoBean
	private TenantSubscriptionService tenantSubscriptionService;

	@BeforeEach
	void setUp() {
		Tenant defaultTenant = new Tenant();
		defaultTenant.setId(1L);
		defaultTenant.setCode("DEFAULT_PLATFORM");
		defaultTenant.setStatus(TenantStatus.ACTIVE);
		when(tenantResolverService.resolveActiveTenantByCodeOrDefault(any())).thenReturn(defaultTenant);
	}

	@Test
	void obsoleteOtpEndpointsAndPublicAdminSignupReturn404() throws Exception {
		mockMvc.perform(post("/api/auth/farmer/send-otp")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mobileNumber\":\"9876543210\"}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(content().string(not(containsString("OTP sent"))));

		mockMvc.perform(post("/api/auth/farmer/verify-otp")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"mobileNumber\":\"9876543210\",\"otp\":\"123456\"}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404));

		mockMvc.perform(post("/api/auth/admin/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"rogue@example.com\",\"password\":\"Admin@123\"}"))
				.andExpect(status().isNotFound());
	}

	@Test
	void farmerApiRegistrationValidatesStrongPasswordAndTermsWithoutMentioningOtp() throws Exception {
		UserSummaryDto created = new UserSummaryDto(
				55L, 1L, "Ramesh Gowda", null, "+919876543210", "kn", "ACTIVE",
				false, false, Set.of("ROLE_FARMER"));
		when(authService.registerFarmer(any())).thenReturn(created);

		String validJson = """
				{
				  "fullName": "Ramesh Gowda",
				  "mobileNumber": "9876543210",
				  "password": "Farmer@123",
				  "confirmPassword": "Farmer@123",
				  "district": "Mandya",
				  "state": "Karnataka",
				  "acceptTerms": true
				}
				""";

		mockMvc.perform(post("/api/auth/farmer/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(validJson))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.message").value("Farmer registered successfully."))
				.andExpect(content().string(not(containsString("OTP"))));

		String weakOrUnacceptedJson = """
				{
				  "fullName": "Ramesh Gowda",
				  "mobileNumber": "12345",
				  "password": "weak",
				  "confirmPassword": "weak",
				  "district": "Mandya",
				  "state": "Karnataka",
				  "acceptTerms": false
				}
				""";

		mockMvc.perform(post("/api/auth/farmer/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(weakOrUnacceptedJson))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.mobileNumber").exists())
				.andExpect(jsonPath("$.fieldErrors.password").exists())
				.andExpect(jsonPath("$.fieldErrors.acceptTerms").exists());
	}

	@Test
	void apiLoginReturnsJwtOnValidAuthAndUniform401OnRoleOrCredentialFailure() throws Exception {
		UserSummaryDto farmer = new UserSummaryDto(
				10L, 1L, "Ramesh", null, "+919876543210", "kn", "ACTIVE",
				false, false, Set.of("ROLE_FARMER"));
		AuthTokenResponse tokenResponse = new AuthTokenResponse("sample.jwt.token", "Bearer", 86400000L, farmer);

		when(authService.loginWithEmailAndPassword(any()))
				.thenReturn(tokenResponse)
				.thenThrow(new BadCredentialsException("Bad credentials"))
				.thenThrow(new InsufficientAuthenticationException("Role mismatch"));

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"9876543210\",\"password\":\"Farmer@123\",\"loginRole\":\"FARMER\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.accessToken").value("sample.jwt.token"));

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"9876543210\",\"password\":\"wrong\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Invalid credentials."));

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"9876543210\",\"password\":\"Farmer@123\",\"loginRole\":\"ADMIN\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Invalid credentials."));
	}
}
