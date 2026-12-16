package com.krushimitra.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.krushimitra.dto.AdvisorQueryCreateRequest;
import com.krushimitra.dto.ApiResponse;
import com.krushimitra.dto.FarmCreateRequest;
import com.krushimitra.dto.FarmerDashboardDto;
import com.krushimitra.dto.FinancialEntryRequest;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.FarmerDashboardService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/farmer")
@PreAuthorize("hasRole('FARMER')")
public class FarmerApiController {

	private final FarmerDashboardService farmerDashboardService;

	public FarmerApiController(FarmerDashboardService farmerDashboardService) {
		this.farmerDashboardService = farmerDashboardService;
	}

	@GetMapping("/dashboard")
	public ResponseEntity<ApiResponse<FarmerDashboardDto>> dashboard(
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(farmerDashboardService.getDashboard(principal.getUserId())));
	}

	@PostMapping("/farms")
	public ResponseEntity<ApiResponse<Void>> addFarm(
			@Valid @RequestBody FarmCreateRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		farmerDashboardService.addFarm(principal.getUserId(), request);
		return ResponseEntity.ok(ApiResponse.ok("Farm created.", null));
	}

	// Routed under /dashboard/finance because FinanceApiController owns POST /api/farmer/finance.
	@PostMapping("/dashboard/finance")
	public ResponseEntity<ApiResponse<Void>> addFinancialEntry(
			@Valid @RequestBody FinancialEntryRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		farmerDashboardService.addFinancialEntry(principal.getUserId(), request);
		return ResponseEntity.ok(ApiResponse.ok("Financial entry saved.", null));
	}

	@PostMapping("/queries")
	public ResponseEntity<ApiResponse<Void>> submitQuery(
			@Valid @RequestBody AdvisorQueryCreateRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		farmerDashboardService.submitAdvisorQuery(principal.getUserId(), request);
		return ResponseEntity.ok(ApiResponse.ok("Advisor query submitted.", null));
	}
}
