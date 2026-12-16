package com.krushimitra.controller;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.krushimitra.dto.AdvisorRegisterRequest;
import com.krushimitra.dto.ApiResponse;
import com.krushimitra.dto.AuthLoginRequest;
import com.krushimitra.dto.AuthTokenResponse;
import com.krushimitra.dto.FarmerRegisterRequest;
import com.krushimitra.dto.ForgotPasswordRequest;
import com.krushimitra.dto.ResetPasswordRequest;
import com.krushimitra.dto.SubscriptionPlanDetailDto;
import com.krushimitra.dto.TenantOnboardingRequest;
import com.krushimitra.dto.TenantUsageDto;
import com.krushimitra.dto.UserSummaryDto;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.AuthService;
import com.krushimitra.service.TenantSubscriptionService;

import jakarta.validation.Valid;

/**
 * REST API endpoints for authentication, registration, password recovery, and JWT issuance.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthApiController {

	private final AuthService authService;
	private final TenantSubscriptionService tenantSubscriptionService;

	public AuthApiController(AuthService authService) {
		this(authService, null);
	}

	@Autowired
	public AuthApiController(AuthService authService, TenantSubscriptionService tenantSubscriptionService) {
		this.authService = authService;
		this.tenantSubscriptionService = tenantSubscriptionService;
	}

	@PostMapping("/farmer/register")
	public ResponseEntity<ApiResponse<UserSummaryDto>> registerFarmer(
			@Valid @RequestBody FarmerRegisterRequest request) {
		UserSummaryDto user = authService.registerFarmer(request);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.ok("Farmer registered successfully.", user));
	}

	@PostMapping("/advisor/register")
	public ResponseEntity<ApiResponse<UserSummaryDto>> registerAdvisor(
			@Valid @RequestBody AdvisorRegisterRequest request) {
		UserSummaryDto user = authService.registerAdvisor(request);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.ok("Advisor registered. Please verify email and await admin approval.", user));
	}

	@GetMapping("/verify-email")
	public ResponseEntity<ApiResponse<Void>> verifyEmail(@RequestParam("token") String token) {
		authService.verifyEmailToken(token);
		return ResponseEntity.ok(ApiResponse.ok("Email verified successfully.", null));
	}

	@PostMapping("/login")
	public ResponseEntity<ApiResponse<AuthTokenResponse>> login(@Valid @RequestBody AuthLoginRequest request) {
		AuthTokenResponse tokenResponse = authService.loginWithEmailAndPassword(request);
		return ResponseEntity.ok(ApiResponse.ok("Authenticated successfully.", tokenResponse));
	}

	@PostMapping("/forgot-password")
	public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
		authService.requestPasswordReset(request);
		return ResponseEntity.ok(ApiResponse.ok(
				"If an account exists for that email, a reset link has been sent.", null));
	}

	@PostMapping("/reset-password")
	public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
		authService.resetPassword(request);
		return ResponseEntity.ok(ApiResponse.ok("Password reset successfully.", null));
	}

	@GetMapping("/me")
	public ResponseEntity<ApiResponse<UserSummaryDto>> currentUser(
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		Set<String> roles = principal.getAuthorities().stream()
				.map(GrantedAuthority::getAuthority)
				.collect(Collectors.toUnmodifiableSet());
		UserSummaryDto summary = new UserSummaryDto(
				principal.getUserId(),
				principal.getTenantId(),
				principal.getFullName(),
				principal.getEmail(),
				principal.getMobileNumber(),
				principal.getPreferredLanguage(),
				"ACTIVE",
				true,
				true,
				roles
		);
		return ResponseEntity.ok(ApiResponse.ok(summary));
	}

	@GetMapping("/plans")
	public ResponseEntity<ApiResponse<List<SubscriptionPlanDetailDto>>> publicPlans() {
		return ResponseEntity.ok(ApiResponse.ok(tenantSubscriptionService.getPlans(true)));
	}

	@PostMapping("/tenant/register")
	public ResponseEntity<ApiResponse<TenantUsageDto>> registerTenant(
			@Valid @RequestBody TenantOnboardingRequest request) {
		TenantUsageDto created = tenantSubscriptionService.onboardTenantOrganization(request);
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(ApiResponse.ok("Organization tenant registered.", created));
	}
}
