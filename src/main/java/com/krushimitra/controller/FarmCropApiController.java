package com.krushimitra.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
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
import com.krushimitra.dto.CropActivityDto;
import com.krushimitra.dto.CropActivityRequest;
import com.krushimitra.dto.CropCatalogItemDto;
import com.krushimitra.dto.CropCycleCreateRequest;
import com.krushimitra.dto.CropCycleDetailDto;
import com.krushimitra.dto.CropCycleUpdateRequest;
import com.krushimitra.dto.CropRecommendationResponseDto;
import com.krushimitra.dto.FarmCreateRequest;
import com.krushimitra.dto.FarmCropReportDto;
import com.krushimitra.dto.FarmDetailDto;
import com.krushimitra.dto.FarmSummaryDto;
import com.krushimitra.dto.FieldDetailDto;
import com.krushimitra.dto.FieldRequest;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.CropManagementService;
import com.krushimitra.service.CropRecommendationService;
import com.krushimitra.service.FarmManagementService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/farmer")
@PreAuthorize("hasRole('FARMER')")
public class FarmCropApiController {

	private final FarmManagementService farmManagementService;
	private final CropManagementService cropManagementService;
	private final CropRecommendationService cropRecommendationService;

	public FarmCropApiController(
			FarmManagementService farmManagementService,
			CropManagementService cropManagementService) {
		this(farmManagementService, cropManagementService, null);
	}

	@Autowired
	public FarmCropApiController(
			FarmManagementService farmManagementService,
			CropManagementService cropManagementService,
			CropRecommendationService cropRecommendationService) {
		this.farmManagementService = farmManagementService;
		this.cropManagementService = cropManagementService;
		this.cropRecommendationService = cropRecommendationService;
	}

	@GetMapping("/farms")
	public ResponseEntity<ApiResponse<List<FarmSummaryDto>>> listFarms(
			@RequestParam(defaultValue = "false") boolean includeArchived,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				farmManagementService.getFarmerFarms(principal.getUserId(), includeArchived)));
	}

	@GetMapping("/farms/{farmId}")
	public ResponseEntity<ApiResponse<FarmDetailDto>> getFarm(
			@PathVariable Long farmId,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				farmManagementService.getFarmDetails(principal.getUserId(), farmId)));
	}

	@PutMapping("/farms/{farmId}")
	public ResponseEntity<ApiResponse<FarmSummaryDto>> updateFarm(
			@PathVariable Long farmId,
			@Valid @RequestBody FarmCreateRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Farm updated.",
				farmManagementService.updateFarm(principal.getUserId(), farmId, request)));
	}

	@PostMapping("/farms/{farmId}/archive")
	public ResponseEntity<ApiResponse<Void>> archiveFarm(
			@PathVariable Long farmId,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		farmManagementService.archiveFarm(principal.getUserId(), farmId);
		return ResponseEntity.ok(ApiResponse.ok("Farm archived.", null));
	}

	@PostMapping("/farms/{farmId}/fields")
	public ResponseEntity<ApiResponse<FieldDetailDto>> addField(
			@PathVariable Long farmId,
			@Valid @RequestBody FieldRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
				"Field added.",
				farmManagementService.createField(principal.getUserId(), farmId, request)));
	}

	@GetMapping("/crops/catalogue")
	public ResponseEntity<ApiResponse<List<CropCatalogItemDto>>> catalogue() {
		return ResponseEntity.ok(ApiResponse.ok(cropManagementService.getActiveCropCatalogue()));
	}

	@GetMapping("/crops/recommendations")
	public ResponseEntity<ApiResponse<CropRecommendationResponseDto>> recommendations(
			@RequestParam(required = false) String season,
			@RequestParam(required = false) String soilType,
			@RequestParam(required = false) Boolean irrigationAvailable,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				cropRecommendationService.getRecommendations(
						principal.getUserId(), season, soilType, irrigationAvailable)));
	}

	@GetMapping("/cycles")
	public ResponseEntity<ApiResponse<List<CropCycleDetailDto>>> listCycles(
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				cropManagementService.getCropCyclesForFarmer(principal.getUserId())));
	}

	@PostMapping("/cycles")
	public ResponseEntity<ApiResponse<CropCycleDetailDto>> createCycle(
			@Valid @RequestBody CropCycleCreateRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
				"Crop cycle created.",
				cropManagementService.createCropCycle(principal.getUserId(), request)));
	}

	@GetMapping("/cycles/{cycleId}")
	public ResponseEntity<ApiResponse<CropCycleDetailDto>> getCycle(
			@PathVariable Long cycleId,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				cropManagementService.getCropCycleDetails(principal.getUserId(), cycleId)));
	}

	@PutMapping("/cycles/{cycleId}")
	public ResponseEntity<ApiResponse<CropCycleDetailDto>> updateCycle(
			@PathVariable Long cycleId,
			@Valid @RequestBody CropCycleUpdateRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Crop cycle updated.",
				cropManagementService.updateCropCycle(principal.getUserId(), cycleId, request)));
	}

	@PostMapping("/cycles/{cycleId}/activities")
	public ResponseEntity<ApiResponse<CropActivityDto>> addActivity(
			@PathVariable Long cycleId,
			@Valid @RequestBody CropActivityRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
				"Activity added.",
				cropManagementService.addCropActivity(principal.getUserId(), cycleId, request)));
	}

	@GetMapping("/reports")
	public ResponseEntity<ApiResponse<FarmCropReportDto>> reports(
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				cropManagementService.getFarmAndCropReports(principal.getUserId())));
	}
}
