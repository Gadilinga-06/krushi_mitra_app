package com.krushimitra.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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

import com.krushimitra.dto.AdvisorArticleRequest;
import com.krushimitra.dto.AdvisorAvailabilityRequest;
import com.krushimitra.dto.AdvisorQueryReplyRequest;
import com.krushimitra.dto.DiseaseGuidanceRequest;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.AdvisorDashboardService;
import com.krushimitra.service.DiseaseIdentificationService;
import com.krushimitra.service.DiseaseIdentificationService.AuthorizedImage;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/advisor")
@PreAuthorize("hasRole('ADVISOR')")
public class AdvisorDashboardController {

	private final AdvisorDashboardService advisorDashboardService;
	private final DiseaseIdentificationService diseaseIdentificationService;

	public AdvisorDashboardController(
			AdvisorDashboardService advisorDashboardService,
			DiseaseIdentificationService diseaseIdentificationService) {
		this.advisorDashboardService = advisorDashboardService;
		this.diseaseIdentificationService = diseaseIdentificationService;
	}

	@GetMapping("/dashboard")
	public String dashboard(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@RequestParam(name = "status", defaultValue = "") String status,
			@RequestParam(name = "search", defaultValue = "") String search,
			@RequestParam(name = "page", defaultValue = "0") int page,
			Model model) {
		Long advisorId = principal.getUserId();
		var stats = advisorDashboardService.getStats(advisorId);

		model.addAttribute("advisorName", principal.getFullName());
		model.addAttribute("email", principal.getEmail());
		model.addAttribute("tenantId", principal.getTenantId());
		model.addAttribute("stats", stats);
		model.addAttribute("queriesPage", advisorDashboardService.searchQueries(advisorId, status, search, page, 10));
		model.addAttribute("statusFilter", status);
		model.addAttribute("search", search);
		model.addAttribute("diseasePage", advisorDashboardService.getDiseaseRecordsForReview(0, 10));
		model.addAttribute("articlesPage", advisorDashboardService.getMyArticles(advisorId, 0, 10));
		model.addAttribute("assignedFarmers", advisorDashboardService.getAssignedFarmers(advisorId));

		if (!model.containsAttribute("articleRequest")) {
			model.addAttribute("articleRequest", new AdvisorArticleRequest());
		}
		if (!model.containsAttribute("availabilityRequest")) {
			AdvisorAvailabilityRequest availabilityReq = new AdvisorAvailabilityRequest();
			availabilityReq.setAvailableForConsultation(stats.availableForConsultation());
			availabilityReq.setAvailabilityNote(stats.availabilityNote());
			model.addAttribute("availabilityRequest", availabilityReq);
		}
		return "dashboard/advisor-dashboard";
	}

	@PostMapping("/queries/{queryId}/reply")
	public String replyToQuery(
			@PathVariable("queryId") Long queryId,
			@Valid @ModelAttribute AdvisorQueryReplyRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/advisor/dashboard#queries-section";
		}
		advisorDashboardService.replyToQuery(principal.getUserId(), queryId, request);
		redirectAttributes.addFlashAttribute("successMessage", "Response sent to farmer.");
		return "redirect:/advisor/dashboard#queries-section";
	}

	@PostMapping("/diseases/{recordId}/guidance")
	public String addDiseaseGuidance(
			@PathVariable("recordId") Long recordId,
			@Valid @ModelAttribute DiseaseGuidanceRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/advisor/dashboard#disease-section";
		}
		advisorDashboardService.addDiseaseGuidance(principal.getUserId(), recordId, request);
		redirectAttributes.addFlashAttribute("successMessage", "Disease guidance updated.");
		return "redirect:/advisor/dashboard#disease-section";
	}

	@GetMapping("/disease-images/{recordId}")
	public ResponseEntity<byte[]> viewFarmerDiseaseImage(
			@PathVariable("recordId") Long recordId,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		AuthorizedImage image = diseaseIdentificationService.loadAuthorizedImageForAdvisor(
				principal.getUserId(), recordId);
		return ResponseEntity.ok()
				.cacheControl(CacheControl.noStore().cachePrivate())
				.header("X-Content-Type-Options", "nosniff")
				.contentType(MediaType.parseMediaType(image.contentType()))
				.body(image.bytes());
	}

	@PostMapping("/articles")
	public String publishArticle(
			@Valid @ModelAttribute("articleRequest") AdvisorArticleRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/advisor/dashboard#articles-section";
		}
		advisorDashboardService.publishArticle(principal.getUserId(), request);
		redirectAttributes.addFlashAttribute("successMessage", "Agricultural article published.");
		return "redirect:/advisor/dashboard#articles-section";
	}

	@PostMapping("/availability")
	public String updateAvailability(
			@Valid @ModelAttribute("availabilityRequest") AdvisorAvailabilityRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		advisorDashboardService.updateAvailability(principal.getUserId(), request);
		redirectAttributes.addFlashAttribute("successMessage", "Availability updated.");
		return "redirect:/advisor/dashboard#profile-section";
	}
}
