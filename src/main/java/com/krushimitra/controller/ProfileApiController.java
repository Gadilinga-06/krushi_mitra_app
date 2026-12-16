package com.krushimitra.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.krushimitra.dto.AdvisorProfileDto;
import com.krushimitra.dto.AdvisorProfileUpdateRequest;
import com.krushimitra.dto.ApiResponse;
import com.krushimitra.dto.ChangePasswordRequest;
import com.krushimitra.dto.FarmerProfileDto;
import com.krushimitra.dto.FarmerProfileUpdateRequest;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.ProfileService;

import jakarta.validation.Valid;

/**
 * REST endpoints for Farmer and Advisor self-service profile and password updates.
 */
@RestController
public class ProfileApiController {

	private final ProfileService profileService;

	public ProfileApiController(ProfileService profileService) {
		this.profileService = profileService;
	}

	@GetMapping("/api/farmer/profile")
	@PreAuthorize("hasRole('FARMER')")
	public ResponseEntity<ApiResponse<FarmerProfileDto>> getFarmerProfile(
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(profileService.getFarmerProfile(principal.getUserId())));
	}

	@PutMapping("/api/farmer/profile")
	@PreAuthorize("hasRole('FARMER')")
	public ResponseEntity<ApiResponse<FarmerProfileDto>> updateFarmerProfile(
			@Valid @RequestBody FarmerProfileUpdateRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Farmer profile updated.",
				profileService.updateFarmerProfile(principal.getUserId(), request)));
	}

	@PostMapping("/api/farmer/profile/password")
	@PreAuthorize("hasRole('FARMER')")
	public ResponseEntity<ApiResponse<Void>> changeFarmerPassword(
			@Valid @RequestBody ChangePasswordRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		profileService.changePassword(principal.getUserId(), "ROLE_FARMER", request);
		return ResponseEntity.ok(ApiResponse.ok("Password updated.", null));
	}

	@GetMapping("/api/advisor/profile")
	@PreAuthorize("hasRole('ADVISOR')")
	public ResponseEntity<ApiResponse<AdvisorProfileDto>> getAdvisorProfile(
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(profileService.getAdvisorProfile(principal.getUserId())));
	}

	@PutMapping("/api/advisor/profile")
	@PreAuthorize("hasRole('ADVISOR')")
	public ResponseEntity<ApiResponse<AdvisorProfileDto>> updateAdvisorProfile(
			@Valid @RequestBody AdvisorProfileUpdateRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Advisor profile updated.",
				profileService.updateAdvisorProfile(principal.getUserId(), request)));
	}

	@PostMapping("/api/advisor/profile/password")
	@PreAuthorize("hasRole('ADVISOR')")
	public ResponseEntity<ApiResponse<Void>> changeAdvisorPassword(
			@Valid @RequestBody ChangePasswordRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		profileService.changePassword(principal.getUserId(), "ROLE_ADVISOR", request);
		return ResponseEntity.ok(ApiResponse.ok("Password updated.", null));
	}
}
