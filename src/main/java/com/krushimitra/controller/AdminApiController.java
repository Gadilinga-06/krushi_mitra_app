package com.krushimitra.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.krushimitra.constants.SubscriptionStatus;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.dto.AdminAnnouncementDto;
import com.krushimitra.dto.AdminCropDto;
import com.krushimitra.dto.AdminDashboardStatsDto;
import com.krushimitra.dto.AdminTenantCreateRequest;
import com.krushimitra.dto.AdvisorApprovalDto;
import com.krushimitra.dto.AiProviderSettingsDto;
import com.krushimitra.dto.AiProviderSettingsRequest;
import com.krushimitra.dto.AnnouncementRequest;
import com.krushimitra.dto.ApiResponse;
import com.krushimitra.dto.AuditLogDto;
import com.krushimitra.dto.CommodityDto;
import com.krushimitra.dto.CommodityRequest;
import com.krushimitra.dto.CropRequest;
import com.krushimitra.dto.DiseaseCatalogDto;
import com.krushimitra.dto.DiseaseCatalogRequest;
import com.krushimitra.dto.SubscriptionAssignRequest;
import com.krushimitra.dto.SubscriptionPlanDetailDto;
import com.krushimitra.dto.SubscriptionPlanRequest;
import com.krushimitra.dto.SubscriptionSummaryDto;
import com.krushimitra.dto.TenantSettingsRequest;
import com.krushimitra.dto.TenantSummaryDto;
import com.krushimitra.dto.TenantUsageDto;
import com.krushimitra.dto.UserSummaryDto;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.AdminDashboardService;
import com.krushimitra.service.AdvisorManagementService;
import com.krushimitra.service.DiseaseIdentificationService;
import com.krushimitra.service.TenantSubscriptionService;
import com.krushimitra.service.WeatherIntegrationService;
import com.krushimitra.utils.IndianDistrictGeoRegistry;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminApiController {

	private final AdvisorManagementService advisorManagementService;
	private final AdminDashboardService adminDashboardService;
	private final DiseaseIdentificationService diseaseIdentificationService;
	private final TenantSubscriptionService tenantSubscriptionService;
	private final WeatherIntegrationService weatherIntegrationService;

	public AdminApiController(
			AdvisorManagementService advisorManagementService,
			AdminDashboardService adminDashboardService,
			DiseaseIdentificationService diseaseIdentificationService) {
		this(advisorManagementService, adminDashboardService, diseaseIdentificationService, null, null);
	}

	public AdminApiController(
			AdvisorManagementService advisorManagementService,
			AdminDashboardService adminDashboardService,
			DiseaseIdentificationService diseaseIdentificationService,
			TenantSubscriptionService tenantSubscriptionService) {
		this(advisorManagementService, adminDashboardService, diseaseIdentificationService,
				tenantSubscriptionService, null);
	}

	@Autowired
	public AdminApiController(
			AdvisorManagementService advisorManagementService,
			AdminDashboardService adminDashboardService,
			DiseaseIdentificationService diseaseIdentificationService,
			TenantSubscriptionService tenantSubscriptionService,
			WeatherIntegrationService weatherIntegrationService) {
		this.advisorManagementService = advisorManagementService;
		this.adminDashboardService = adminDashboardService;
		this.diseaseIdentificationService = diseaseIdentificationService;
		this.tenantSubscriptionService = tenantSubscriptionService;
		this.weatherIntegrationService = weatherIntegrationService;
	}

	@GetMapping("/stats")
	public ResponseEntity<ApiResponse<AdminDashboardStatsDto>> stats() {
		return ResponseEntity.ok(ApiResponse.ok(adminDashboardService.getStats()));
	}

	@GetMapping("/users")
	public ResponseEntity<ApiResponse<Page<UserSummaryDto>>> users(
			@RequestParam(defaultValue = "") String search,
			@RequestParam(defaultValue = "") String role,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size,
			@RequestParam(defaultValue = "createdAt") String sortBy,
			@RequestParam(defaultValue = "desc") String sortDir) {
		return ResponseEntity.ok(ApiResponse.ok(
				adminDashboardService.searchUsers(search, role, page, size, sortBy, sortDir)));
	}

	@PostMapping("/users/{userId}/status")
	public ResponseEntity<ApiResponse<UserSummaryDto>> updateUserStatus(
			@PathVariable Long userId,
			@RequestParam UserStatus status,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"User status updated.",
				adminDashboardService.updateUserStatus(userId, status, principal.getUserId())));
	}

	@GetMapping("/advisors/pending")
	public ResponseEntity<ApiResponse<List<AdvisorApprovalDto>>> pendingAdvisors() {
		return ResponseEntity.ok(ApiResponse.ok(advisorManagementService.getPendingAdvisors()));
	}

	@PostMapping("/advisors/{profileId}/approve")
	public ResponseEntity<ApiResponse<AdvisorApprovalDto>> approveAdvisor(
			@PathVariable Long profileId,
			@RequestParam(defaultValue = "false") boolean confirmUnverifiedEmail,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		AdvisorApprovalDto result = confirmUnverifiedEmail
				? advisorManagementService.approveAdvisor(profileId, principal.getUserId(), true)
				: advisorManagementService.approveAdvisor(profileId, principal.getUserId());
		return ResponseEntity.ok(ApiResponse.ok("Advisor approved.", result));
	}

	@PostMapping("/advisors/{profileId}/reject")
	public ResponseEntity<ApiResponse<AdvisorApprovalDto>> rejectAdvisor(
			@PathVariable Long profileId,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Advisor rejected.",
				advisorManagementService.rejectAdvisor(profileId, principal.getUserId())
		));
	}

	@GetMapping("/audits")
	public ResponseEntity<ApiResponse<Page<AuditLogDto>>> audits(
			@RequestParam(defaultValue = "") String action,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return ResponseEntity.ok(ApiResponse.ok(adminDashboardService.getAuditLogs(action, page, size)));
	}

	@GetMapping("/diseases/catalogue")
	public ResponseEntity<ApiResponse<Page<DiseaseCatalogDto>>> diseaseCatalogue(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return ResponseEntity.ok(ApiResponse.ok(
				diseaseIdentificationService.getManageableDiseaseCatalogue(page, size)));
	}

	@PostMapping("/diseases/catalogue")
	public ResponseEntity<ApiResponse<DiseaseCatalogDto>> createDiseaseCatalogueEntry(
			@Valid @RequestBody DiseaseCatalogRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Disease catalogue entry created.",
				diseaseIdentificationService.createDiseaseCatalogEntry(request, principal.getUserId())));
	}

	@GetMapping("/diseases/ai-settings")
	public ResponseEntity<ApiResponse<AiProviderSettingsDto>> getAiSettings() {
		return ResponseEntity.ok(ApiResponse.ok(diseaseIdentificationService.getAiProviderSettings()));
	}

	@PostMapping("/diseases/ai-settings")
	public ResponseEntity<ApiResponse<AiProviderSettingsDto>> updateAiSettings(
			@Valid @RequestBody AiProviderSettingsRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"AI provider configuration updated.",
				diseaseIdentificationService.updateAiProviderSettings(request, principal.getUserId())));
	}

	@GetMapping("/tenants/usage")
	public ResponseEntity<ApiResponse<List<TenantUsageDto>>> tenantUsages() {
		return ResponseEntity.ok(ApiResponse.ok(tenantSubscriptionService.getManageableTenantUsages()));
	}

	@PostMapping("/tenants")
	public ResponseEntity<ApiResponse<TenantUsageDto>> createTenant(
			@Valid @RequestBody AdminTenantCreateRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
				"Tenant organization created.",
				tenantSubscriptionService.createTenantByAdmin(request, principal.getUserId())));
	}

	@PutMapping("/tenants/{tenantId}/settings")
	public ResponseEntity<ApiResponse<TenantUsageDto>> updateTenantSettings(
			@PathVariable Long tenantId,
			@Valid @RequestBody TenantSettingsRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Tenant settings updated.",
				tenantSubscriptionService.updateTenantSettings(tenantId, request, principal.getUserId())));
	}

	@PostMapping("/tenants/{tenantId}/status")
	public ResponseEntity<ApiResponse<TenantSummaryDto>> updateTenantStatus(
			@PathVariable Long tenantId,
			@RequestParam TenantStatus status,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Tenant status updated.",
				adminDashboardService.updateTenantStatus(tenantId, status, principal.getUserId())));
	}

	@GetMapping("/plans")
	public ResponseEntity<ApiResponse<List<SubscriptionPlanDetailDto>>> listPlans() {
		return ResponseEntity.ok(ApiResponse.ok(tenantSubscriptionService.getPlans(false)));
	}

	@PostMapping("/plans")
	public ResponseEntity<ApiResponse<SubscriptionPlanDetailDto>> savePlan(
			@Valid @RequestBody SubscriptionPlanRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Subscription plan saved.",
				tenantSubscriptionService.savePlan(request, principal.getUserId())));
	}

	@GetMapping("/subscriptions")
	public ResponseEntity<ApiResponse<Page<SubscriptionSummaryDto>>> listSubscriptions(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return ResponseEntity.ok(ApiResponse.ok(adminDashboardService.getSubscriptions(page, size)));
	}

	@PostMapping("/subscriptions/assign")
	public ResponseEntity<ApiResponse<SubscriptionSummaryDto>> assignSubscription(
			@Valid @RequestBody SubscriptionAssignRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Subscription assigned.",
				tenantSubscriptionService.assignOrRenewSubscription(request, principal.getUserId())));
	}

	@PostMapping("/subscriptions/{subscriptionId}/status")
	public ResponseEntity<ApiResponse<SubscriptionSummaryDto>> updateSubscriptionStatus(
			@PathVariable Long subscriptionId,
			@RequestParam SubscriptionStatus status,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Subscription status updated.",
				adminDashboardService.updateSubscriptionStatus(subscriptionId, status, principal.getUserId())));
	}

	@PostMapping("/subscriptions/lifecycle-check")
	public ResponseEntity<ApiResponse<Map<String, Object>>> runSubscriptionLifecycleCheck() {
		int processed = tenantSubscriptionService != null ? tenantSubscriptionService.processSubscriptionLifecycle() : 0;
		return ResponseEntity.ok(ApiResponse.ok(
				"Subscription lifecycle check completed.",
				Map.of("processedCount", processed)));
	}

	@GetMapping("/crops")
	public ResponseEntity<ApiResponse<Page<AdminCropDto>>> listCrops(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return ResponseEntity.ok(ApiResponse.ok(adminDashboardService.getCrops(page, size)));
	}

	@PostMapping("/crops")
	public ResponseEntity<ApiResponse<AdminCropDto>> createCrop(
			@Valid @RequestBody CropRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
				"Crop added.",
				adminDashboardService.createCrop(request, principal.getUserId())));
	}

	@GetMapping("/commodities")
	public ResponseEntity<ApiResponse<List<CommodityDto>>> listCommodities() {
		return ResponseEntity.ok(ApiResponse.ok(adminDashboardService.getCommodities()));
	}

	@PostMapping("/commodities")
	public ResponseEntity<ApiResponse<CommodityDto>> createCommodity(
			@Valid @RequestBody CommodityRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
				"Commodity added.",
				adminDashboardService.createCommodity(request, principal.getUserId())));
	}

	@GetMapping("/announcements")
	public ResponseEntity<ApiResponse<Page<AdminAnnouncementDto>>> listAnnouncements(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return ResponseEntity.ok(ApiResponse.ok(adminDashboardService.getAnnouncements(page, size)));
	}

	@PostMapping("/announcements")
	public ResponseEntity<ApiResponse<AdminAnnouncementDto>> createAnnouncement(
			@Valid @RequestBody AnnouncementRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
				"Announcement published.",
				adminDashboardService.createAnnouncement(request, principal.getUserId())));
	}

	@PostMapping("/weather/sync")
	public ResponseEntity<ApiResponse<Map<String, Object>>> syncWeather(
			@RequestParam(required = false) String state,
			@RequestParam(required = false) String district) {
		if (weatherIntegrationService == null || !weatherIntegrationService.isAnyProviderEnabled()) {
			return ResponseEntity.ok(ApiResponse.ok(
					"Weather provider is disabled.",
					Map.of("enabled", false, "syncedCount", 0)));
		}
		int synced = 0;
		for (var coord : IndianDistrictGeoRegistry.allSupportedDistricts()) {
			if (StringUtils.hasText(district) && !coord.district().equalsIgnoreCase(district.trim())) {
				continue;
			}
			if (StringUtils.hasText(state) && !coord.state().equalsIgnoreCase(state.trim())) {
				continue;
			}
			synced += weatherIntegrationService.syncLocation(
					coord.state(), coord.district(), coord.latitude(), coord.longitude());
		}
		return ResponseEntity.ok(ApiResponse.ok(
				"Weather sync completed.",
				Map.of("enabled", true, "syncedCount", synced)));
	}
}
