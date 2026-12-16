package com.krushimitra.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.krushimitra.constants.AppConstants;
import com.krushimitra.constants.SubscriptionStatus;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.constants.UserStatus;
import com.krushimitra.dto.AdminTenantCreateRequest;
import com.krushimitra.dto.AiProviderSettingsDto;
import com.krushimitra.dto.AiProviderSettingsRequest;
import com.krushimitra.dto.AnnouncementRequest;
import com.krushimitra.dto.CommodityRequest;
import com.krushimitra.dto.CropRequest;
import com.krushimitra.dto.DiseaseCatalogRequest;
import com.krushimitra.dto.GovernmentSchemeRequest;
import com.krushimitra.dto.SubscriptionAssignRequest;
import com.krushimitra.dto.SubscriptionPlanRequest;
import com.krushimitra.dto.TenantSettingsRequest;
import com.krushimitra.dto.TenantUsageDto;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.AdminDashboardService;
import com.krushimitra.service.AdvisorManagementService;
import com.krushimitra.service.DiseaseIdentificationService;
import com.krushimitra.service.TenantSubscriptionService;
import com.krushimitra.service.WeatherIntegrationService;
import com.krushimitra.utils.IndianDistrictGeoRegistry;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminDashboardController {

	private final AdvisorManagementService advisorManagementService;
	private final AdminDashboardService adminDashboardService;
	private final DiseaseIdentificationService diseaseIdentificationService;
	private final TenantSubscriptionService tenantSubscriptionService;
	private final WeatherIntegrationService weatherIntegrationService;

	public AdminDashboardController(
			AdvisorManagementService advisorManagementService,
			AdminDashboardService adminDashboardService,
			DiseaseIdentificationService diseaseIdentificationService) {
		this(advisorManagementService, adminDashboardService, diseaseIdentificationService, null, null);
	}

	public AdminDashboardController(
			AdvisorManagementService advisorManagementService,
			AdminDashboardService adminDashboardService,
			DiseaseIdentificationService diseaseIdentificationService,
			TenantSubscriptionService tenantSubscriptionService) {
		this(advisorManagementService, adminDashboardService, diseaseIdentificationService,
				tenantSubscriptionService, null);
	}

	@Autowired
	public AdminDashboardController(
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

	@GetMapping("/dashboard")
	public String dashboard(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@RequestParam(defaultValue = "") String search,
			@RequestParam(defaultValue = "") String role,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "createdAt") String sortBy,
			@RequestParam(defaultValue = "desc") String sortDir,
			@RequestParam(defaultValue = "") String auditAction,
			Model model) {
		model.addAttribute("adminName", principal.getFullName());
		model.addAttribute("tenantId", principal.getTenantId());
		model.addAttribute("stats", adminDashboardService.getStats());
		model.addAttribute("usersPage", adminDashboardService.searchUsers(search, role, page, 8, sortBy, sortDir));
		model.addAttribute("search", search);
		model.addAttribute("roleFilter", role);
		model.addAttribute("sortBy", sortBy);
		model.addAttribute("sortDir", sortDir);

		model.addAttribute("pendingAdvisors", advisorManagementService.getPendingAdvisors());
		model.addAttribute("allAdvisors", advisorManagementService.getAllAdvisors());
		model.addAttribute("tenantsPage", adminDashboardService.getTenants(0, 10));
		model.addAttribute("plans", adminDashboardService.getSubscriptionPlans());
		model.addAttribute("subscriptionsPage", adminDashboardService.getSubscriptions(0, 10));
		model.addAttribute("cropsPage", adminDashboardService.getCrops(0, 10));
		model.addAttribute("commodities", adminDashboardService.getCommodities());
		model.addAttribute("schemesPage", adminDashboardService.getSchemes(0, 10));
		model.addAttribute("announcementsPage", adminDashboardService.getAnnouncements(0, 10));
		model.addAttribute("auditLogsPage", adminDashboardService.getAuditLogs(auditAction, 0, 15));
		model.addAttribute("auditAction", auditAction);
		model.addAttribute("diseaseCatalogPage", diseaseIdentificationService.getManageableDiseaseCatalogue(0, 12));
		AiProviderSettingsDto aiSettings = diseaseIdentificationService.getAiProviderSettings();
		model.addAttribute("aiSettings", aiSettings);

		if (!model.containsAttribute("cropRequest")) {
			model.addAttribute("cropRequest", new CropRequest());
		}
		if (!model.containsAttribute("commodityRequest")) {
			model.addAttribute("commodityRequest", new CommodityRequest());
		}
		if (!model.containsAttribute("schemeRequest")) {
			model.addAttribute("schemeRequest", new GovernmentSchemeRequest());
		}
		if (!model.containsAttribute("announcementRequest")) {
			model.addAttribute("announcementRequest", new AnnouncementRequest());
		}
		if (!model.containsAttribute("diseaseCatalogRequest")) {
			model.addAttribute("diseaseCatalogRequest", new DiseaseCatalogRequest());
		}
		if (!model.containsAttribute("aiSettingsRequest")) {
			AiProviderSettingsRequest aiReq = new AiProviderSettingsRequest();
			if (aiSettings != null) {
				aiReq.setProviderCode(aiSettings.providerCode());
				aiReq.setIdentificationEnabled(aiSettings.identificationEnabled());
				aiReq.setConfidenceThreshold(aiSettings.confidenceThreshold());
			}
			model.addAttribute("aiSettingsRequest", aiReq);
		}
		return "dashboard/admin-dashboard";
	}

	@PostMapping("/users/{userId}/status")
	public String updateUserStatus(
			@PathVariable Long userId,
			@RequestParam UserStatus status,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		try {
			adminDashboardService.updateUserStatus(userId, status, principal.getUserId());
			redirectAttributes.addFlashAttribute("successMessage", "User status updated to " + status + ".");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/admin/dashboard#users-section";
	}

	@PostMapping("/advisors/{profileId}/approve")
	public String approveAdvisor(
			@PathVariable Long profileId,
			@RequestParam(defaultValue = "false") boolean confirmUnverifiedEmail,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		try {
			if (confirmUnverifiedEmail) {
				advisorManagementService.approveAdvisor(profileId, principal.getUserId(), true);
			} else {
				advisorManagementService.approveAdvisor(profileId, principal.getUserId());
			}
			redirectAttributes.addFlashAttribute("successMessage", "Advisor approved successfully.");
		} catch (BusinessValidationException | ResourceNotFoundException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/admin/dashboard#advisors-section";
	}

	@PostMapping("/advisors/{profileId}/reject")
	public String rejectAdvisor(
			@PathVariable Long profileId,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		advisorManagementService.rejectAdvisor(profileId, principal.getUserId());
		redirectAttributes.addFlashAttribute("successMessage", "Advisor application rejected.");
		return "redirect:/admin/dashboard#advisors-section";
	}

	@PostMapping("/tenants/{tenantId}/status")
	public String updateTenantStatus(
			@PathVariable Long tenantId,
			@RequestParam TenantStatus status,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		try {
			adminDashboardService.updateTenantStatus(tenantId, status, principal.getUserId());
			redirectAttributes.addFlashAttribute("successMessage", "Tenant status updated to " + status + ".");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/admin/dashboard#tenants-section";
	}

	@PostMapping("/subscriptions/{subscriptionId}/status")
	public String updateSubscriptionStatus(
			@PathVariable Long subscriptionId,
			@RequestParam SubscriptionStatus status,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		adminDashboardService.updateSubscriptionStatus(subscriptionId, status, principal.getUserId());
		redirectAttributes.addFlashAttribute("successMessage", "Subscription status updated to " + status + ".");
		return "redirect:/admin/dashboard#subscriptions-section";
	}

	@PostMapping("/agri-info/crops")
	public String createCrop(
			@Valid @ModelAttribute("cropRequest") CropRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/admin/dashboard#agri-section";
		}
		adminDashboardService.createCrop(request, principal.getUserId());
		redirectAttributes.addFlashAttribute("successMessage", "Crop added to catalog.");
		return "redirect:/admin/dashboard#agri-section";
	}

	@PostMapping("/agri-info/commodities")
	public String createCommodity(
			@Valid @ModelAttribute("commodityRequest") CommodityRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/admin/dashboard#agri-section";
		}
		try {
			adminDashboardService.createCommodity(request, principal.getUserId());
			redirectAttributes.addFlashAttribute("successMessage", "Commodity added successfully.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/admin/dashboard#agri-section";
	}

	@PostMapping("/agri-info/schemes")
	public String createScheme(
			@Valid @ModelAttribute("schemeRequest") GovernmentSchemeRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/admin/dashboard#agri-section";
		}
		adminDashboardService.createScheme(request, principal.getUserId());
		redirectAttributes.addFlashAttribute("successMessage", "Government scheme published.");
		return "redirect:/admin/dashboard#agri-section";
	}

	@PostMapping("/agri-info/announcements")
	public String createAnnouncement(
			@Valid @ModelAttribute("announcementRequest") AnnouncementRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/admin/dashboard#agri-section";
		}
		adminDashboardService.createAnnouncement(request, principal.getUserId());
		redirectAttributes.addFlashAttribute("successMessage", "Agricultural announcement published.");
		return "redirect:/admin/dashboard#agri-section";
	}

	@PostMapping("/diseases/catalogue")
	public String createDiseaseCatalogEntry(
			@Valid @ModelAttribute("diseaseCatalogRequest") DiseaseCatalogRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/admin/dashboard#disease-admin-section";
		}
		try {
			diseaseIdentificationService.createDiseaseCatalogEntry(request, principal.getUserId());
			redirectAttributes.addFlashAttribute("successMessage", "Verified disease catalogue entry added.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/admin/dashboard#disease-admin-section";
	}

	@PostMapping("/diseases/ai-settings")
	public String updateAiProviderSettings(
			@Valid @ModelAttribute("aiSettingsRequest") AiProviderSettingsRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/admin/dashboard#disease-admin-section";
		}
		try {
			diseaseIdentificationService.updateAiProviderSettings(request, principal.getUserId());
			redirectAttributes.addFlashAttribute("successMessage", "AI disease identification configuration updated.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/admin/dashboard#disease-admin-section";
	}

	@GetMapping("/tenants")
	public String tenantsAndSubscriptionsPage(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			Model model) {
		Long currentTenantId = principal.getTenantId();
		boolean isPlatformAdmin = AppConstants.DEFAULT_TENANT_ID.equals(currentTenantId);
		TenantUsageDto currentUsage = tenantSubscriptionService.getTenantUsage(currentTenantId);

		model.addAttribute("adminName", principal.getFullName());
		model.addAttribute("isPlatformAdmin", isPlatformAdmin);
		model.addAttribute("currentUsage", currentUsage);
		model.addAttribute("tenantUsages", tenantSubscriptionService.getManageableTenantUsages());
		model.addAttribute("plans", tenantSubscriptionService.getPlans(false));
		model.addAttribute("activePlans", tenantSubscriptionService.getPlans(true));

		if (!model.containsAttribute("tenantCreateRequest")) {
			model.addAttribute("tenantCreateRequest", new AdminTenantCreateRequest());
		}
		if (!model.containsAttribute("tenantSettingsRequest")) {
			TenantSettingsRequest settingsReq = new TenantSettingsRequest();
			settingsReq.setName(currentUsage.tenantName());
			settingsReq.setOrganizationType(currentUsage.organizationType());
			settingsReq.setContactEmail(currentUsage.contactEmail());
			settingsReq.setContactPhone(currentUsage.contactPhone());
			settingsReq.setState(currentUsage.state());
			settingsReq.setDistrict(currentUsage.district());
			settingsReq.setDefaultLanguage(currentUsage.defaultLanguage());
			settingsReq.setWeatherAlertsEnabled(currentUsage.weatherAlertsEnabled());
			settingsReq.setMarketAlertsEnabled(currentUsage.marketAlertsEnabled());
			settingsReq.setSupportHelpline(currentUsage.supportHelpline());
			model.addAttribute("tenantSettingsRequest", settingsReq);
		}
		if (!model.containsAttribute("planRequest")) {
			model.addAttribute("planRequest", new SubscriptionPlanRequest());
		}
		if (!model.containsAttribute("assignRequest")) {
			SubscriptionAssignRequest assignReq = new SubscriptionAssignRequest();
			assignReq.setTenantId(currentTenantId);
			model.addAttribute("assignRequest", assignReq);
		}
		return "admin/tenants";
	}

	@PostMapping("/tenants")
	public String createTenant(
			@Valid @ModelAttribute("tenantCreateRequest") AdminTenantCreateRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/admin/tenants";
		}
		try {
			TenantUsageDto created = tenantSubscriptionService.createTenantByAdmin(request, principal.getUserId());
			redirectAttributes.addFlashAttribute("successMessage",
					"Tenant '" + created.tenantName() + "' (" + created.tenantCode() + ") created.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/admin/tenants";
	}

	@PostMapping("/tenants/{tenantId}/settings")
	public String updateTenantSettings(
			@PathVariable Long tenantId,
			@Valid @ModelAttribute("tenantSettingsRequest") TenantSettingsRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/admin/tenants";
		}
		try {
			tenantSubscriptionService.updateTenantSettings(tenantId, request, principal.getUserId());
			redirectAttributes.addFlashAttribute("successMessage", "Organization settings updated.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/admin/tenants";
	}

	@PostMapping("/plans")
	public String saveSubscriptionPlan(
			@Valid @ModelAttribute("planRequest") SubscriptionPlanRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/admin/tenants";
		}
		try {
			var plan = tenantSubscriptionService.savePlan(request, principal.getUserId());
			redirectAttributes.addFlashAttribute("successMessage", "Subscription plan '" + plan.code() + "' saved.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/admin/tenants";
	}

	@PostMapping("/subscriptions/assign")
	public String assignOrRenewSubscription(
			@Valid @ModelAttribute("assignRequest") SubscriptionAssignRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/admin/tenants";
		}
		try {
			var sub = tenantSubscriptionService.assignOrRenewSubscription(request, principal.getUserId());
			redirectAttributes.addFlashAttribute("successMessage",
					"Subscription updated to " + sub.planName() + " (" + sub.status() + ") until " + sub.endDate() + ".");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/admin/tenants";
	}

	@PostMapping("/subscriptions/process-lifecycle")
	public String triggerLifecycleCheck(RedirectAttributes redirectAttributes) {
		int processed = tenantSubscriptionService.processSubscriptionLifecycle();
		redirectAttributes.addFlashAttribute("successMessage",
				"Subscription lifecycle sweep completed (" + processed + " updates/notifications processed).");
		return "redirect:/admin/tenants";
	}

	@PostMapping("/weather/sync")
	public String syncDistrictWeather(RedirectAttributes redirectAttributes) {
		if (weatherIntegrationService == null || !weatherIntegrationService.isAnyProviderEnabled()) {
			redirectAttributes.addFlashAttribute("errorMessage",
					"Weather provider is disabled. Enable Open-Meteo or IMD to sync weather.");
			return "redirect:/admin/dashboard#agri-section";
		}
		int synced = 0;
		for (var coord : IndianDistrictGeoRegistry.allSupportedDistricts()) {
			try {
				synced += weatherIntegrationService.syncLocation(
						coord.state(), coord.district(), coord.latitude(), coord.longitude());
			} catch (Exception ex) {
				// Continue syncing remaining districts
			}
		}
		redirectAttributes.addFlashAttribute("successMessage",
				"District weather sync completed (" + synced + " observation/forecast records updated).");
		return "redirect:/admin/dashboard#agri-section";
	}
}
