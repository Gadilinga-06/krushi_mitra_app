package com.krushimitra.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.krushimitra.dto.ApiResponse;
import com.krushimitra.dto.GovernmentSchemeRequest;
import com.krushimitra.dto.SchemeCatalogSummaryDto;
import com.krushimitra.dto.SchemeCompletenessStatsDto;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.GovernmentSchemeService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/schemes")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSchemeApiController {

	private final GovernmentSchemeService schemeService;

	public AdminSchemeApiController(GovernmentSchemeService schemeService) {
		this.schemeService = schemeService;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<SchemeCatalogSummaryDto>>> listAllSchemes() {
		return ResponseEntity.ok(ApiResponse.ok(schemeService.getAllSchemesForAdmin()));
	}

	@GetMapping("/completeness")
	public ResponseEntity<ApiResponse<SchemeCompletenessStatsDto>> completeness() {
		return ResponseEntity.ok(ApiResponse.ok(schemeService.getSchemeCompletenessStats()));
	}

	@PostMapping
	public ResponseEntity<ApiResponse<SchemeCatalogSummaryDto>> createScheme(
			@Valid @RequestBody GovernmentSchemeRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Government scheme created.",
				schemeService.createOrUpdateSchemeByAdmin(null, request, principal.getUserId())));
	}

	@PutMapping("/{schemeId}")
	public ResponseEntity<ApiResponse<SchemeCatalogSummaryDto>> updateScheme(
			@PathVariable("schemeId") Long schemeId,
			@Valid @RequestBody GovernmentSchemeRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Government scheme updated.",
				schemeService.createOrUpdateSchemeByAdmin(schemeId, request, principal.getUserId())));
	}

	@PostMapping("/{schemeId}/status")
	public ResponseEntity<ApiResponse<Void>> updateStatus(
			@PathVariable("schemeId") Long schemeId,
			@RequestParam(name = "schemeStatus") String schemeStatus,
			@RequestParam(name = "active", defaultValue = "true") boolean active,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		schemeService.updateSchemeStatusByAdmin(schemeId, schemeStatus, active, principal.getUserId());
		return ResponseEntity.ok(ApiResponse.ok("Scheme status updated.", null));
	}

	@PostMapping("/sync")
	public ResponseEntity<ApiResponse<java.util.Map<String, Object>>> syncFromMyScheme(
			@RequestParam(name = "state", required = false) String state,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		int synced = schemeService.syncFromMyScheme(state, principal.getUserId());
		return ResponseEntity.ok(ApiResponse.ok(
				"myScheme sync completed.",
				java.util.Map.of(
						"enabled", schemeService.isExternalSchemeSyncEnabled(),
						"syncedCount", synced)));
	}
}
