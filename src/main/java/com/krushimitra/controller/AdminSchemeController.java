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

import com.krushimitra.dto.GovernmentSchemeRequest;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.GovernmentSchemeService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/admin/schemes")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSchemeController {

	private final GovernmentSchemeService schemeService;

	public AdminSchemeController(GovernmentSchemeService schemeService) {
		this.schemeService = schemeService;
	}

	@GetMapping
	public String manageSchemes(
			@RequestParam(name = "editId", required = false) Long editId,
			Model model) {
		model.addAttribute("schemes", schemeService.getAllSchemesForAdmin());
		model.addAttribute("completeness", schemeService.getSchemeCompletenessStats());
		model.addAttribute("mySchemeEnabled", schemeService.isExternalSchemeSyncEnabled());
		model.addAttribute("editSchemeId", editId);
		if (!model.containsAttribute("schemeRequest")) {
			model.addAttribute("schemeRequest",
					editId != null ? schemeService.getSchemeFormForAdminEdit(editId) : new GovernmentSchemeRequest());
		}
		return "admin/schemes";
	}

	@PostMapping("/save")
	public String saveScheme(
			@RequestParam(name = "schemeId", required = false) Long schemeId,
			@Valid @ModelAttribute("schemeRequest") GovernmentSchemeRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return schemeId != null ? "redirect:/admin/schemes?editId=" + schemeId : "redirect:/admin/schemes";
		}
		try {
			schemeService.createOrUpdateSchemeByAdmin(schemeId, request, principal.getUserId());
			redirectAttributes.addFlashAttribute("successMessage",
					schemeId != null ? "Government scheme updated." : "Government scheme added.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/admin/schemes";
	}

	@PostMapping("/{schemeId}/status")
	public String updateSchemeStatus(
			@PathVariable("schemeId") Long schemeId,
			@RequestParam(name = "schemeStatus") String schemeStatus,
			@RequestParam(name = "active", defaultValue = "true") boolean active,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		schemeService.updateSchemeStatusByAdmin(schemeId, schemeStatus, active, principal.getUserId());
		redirectAttributes.addFlashAttribute("successMessage", "Scheme status updated to " + schemeStatus + ".");
		return "redirect:/admin/schemes";
	}

	@PostMapping("/sync")
	public String syncFromMyScheme(
			@RequestParam(name = "state", required = false) String state,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (!schemeService.isExternalSchemeSyncEnabled()) {
			redirectAttributes.addFlashAttribute("errorMessage",
					"myScheme API Setu sync is disabled. Set MYSCHEME_API_ENABLED=true and MYSCHEME_API_KEY to enable.");
			return "redirect:/admin/schemes";
		}
		int synced = schemeService.syncFromMyScheme(state, principal.getUserId());
		redirectAttributes.addFlashAttribute("successMessage",
				"Synced " + synced + " scheme(s) from myScheme / API Setu without overwriting local curations.");
		return "redirect:/admin/schemes";
	}
}
