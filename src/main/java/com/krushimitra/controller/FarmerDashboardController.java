package com.krushimitra.controller;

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

import com.krushimitra.dto.AdvisorQueryCreateRequest;
import com.krushimitra.dto.CropCycleCreateRequest;
import com.krushimitra.dto.FarmCreateRequest;
import com.krushimitra.dto.FinancialEntryRequest;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.FarmerDashboardService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/farmer")
@PreAuthorize("hasRole('FARMER')")
public class FarmerDashboardController {

	private final FarmerDashboardService farmerDashboardService;

	public FarmerDashboardController(FarmerDashboardService farmerDashboardService) {
		this.farmerDashboardService = farmerDashboardService;
	}

	@GetMapping("/dashboard")
	public String dashboard(@AuthenticationPrincipal CustomUserPrincipal principal, Model model) {
		model.addAttribute("dashboard", farmerDashboardService.getDashboard(principal.getUserId()));
		if (!model.containsAttribute("farmCreateRequest")) {
			model.addAttribute("farmCreateRequest", new FarmCreateRequest());
		}
		if (!model.containsAttribute("cropCycleCreateRequest")) {
			model.addAttribute("cropCycleCreateRequest", new CropCycleCreateRequest());
		}
		if (!model.containsAttribute("financialEntryRequest")) {
			model.addAttribute("financialEntryRequest", new FinancialEntryRequest());
		}
		if (!model.containsAttribute("advisorQueryCreateRequest")) {
			model.addAttribute("advisorQueryCreateRequest", new AdvisorQueryCreateRequest());
		}
		return "dashboard/farmer-dashboard";
	}

	@PostMapping("/farms")
	public String addFarm(
			@Valid @ModelAttribute("farmCreateRequest") FarmCreateRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/farmer/dashboard#farms-section";
		}
		farmerDashboardService.addFarm(principal.getUserId(), request);
		redirectAttributes.addFlashAttribute("successMessage", "Farm added successfully!");
		return "redirect:/farmer/dashboard#farms-section";
	}

	@PostMapping("/crops")
	public String addCropCycle(
			@Valid @ModelAttribute("cropCycleCreateRequest") CropCycleCreateRequest request,
			BindingResult bindingResult,
			@RequestParam(defaultValue = "dashboard") String returnTo,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		String redirectTarget = "crops".equalsIgnoreCase(returnTo)
				? "redirect:/farmer/crops"
				: "redirect:/farmer/dashboard#crops-section";
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return redirectTarget;
		}
		try {
			farmerDashboardService.addCropCycle(principal.getUserId(), request);
			redirectAttributes.addFlashAttribute("successMessage", "Crop cycle started!");
		} catch (BusinessValidationException | ResourceNotFoundException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return redirectTarget;
	}

	@PostMapping("/finance")
	public String addFinancialEntry(
			@Valid @ModelAttribute("financialEntryRequest") FinancialEntryRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/farmer/dashboard#finance-section";
		}
		try {
			farmerDashboardService.addFinancialEntry(principal.getUserId(), request);
			redirectAttributes.addFlashAttribute("successMessage", "Financial entry saved.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/farmer/dashboard#finance-section";
	}

	@PostMapping("/queries")
	public String submitAdvisorQuery(
			@Valid @ModelAttribute("advisorQueryCreateRequest") AdvisorQueryCreateRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/farmer/dashboard#advisor-section";
		}
		farmerDashboardService.submitAdvisorQuery(principal.getUserId(), request);
		redirectAttributes.addFlashAttribute("successMessage", "Your question has been sent to an advisor.");
		return "redirect:/farmer/dashboard#advisor-section";
	}

	@PostMapping("/notifications/{notificationId}/read")
	public String markNotificationRead(
			@PathVariable Long notificationId,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		farmerDashboardService.markNotificationRead(principal.getUserId(), notificationId);
		return "redirect:/farmer/dashboard";
	}

	@PostMapping("/language")
	public String updateLanguage(
			@RequestParam String lang,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		String safeLang = switch (lang != null ? lang.trim().toLowerCase() : "en") {
			case "kn", "hi", "te", "ta", "en" -> lang.trim().toLowerCase();
			default -> "en";
		};
		farmerDashboardService.updatePreferredLanguage(principal.getUserId(), safeLang);
		return "redirect:/farmer/dashboard?lang=" + safeLang;
	}
}
