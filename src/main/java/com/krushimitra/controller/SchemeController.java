package com.krushimitra.controller;

import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.krushimitra.constants.SchemeApplicationStatus;
import com.krushimitra.dto.FarmerEligibilityProfileDto;
import com.krushimitra.dto.FarmerEligibilityProfileRequest;
import com.krushimitra.dto.SchemeApplicationRequest;
import com.krushimitra.dto.SchemeDetailDto;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.GovernmentSchemeService;
import com.krushimitra.service.GovernmentSchemeService.AuthorizedDocument;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/farmer/schemes")
@PreAuthorize("hasRole('FARMER')")
public class SchemeController {

	private static final List<String> SCHEME_CATEGORIES = List.of(
			"Farmer Income Support",
			"Crop Insurance",
			"Agricultural Loans",
			"Irrigation Subsidies",
			"Equipment Subsidies",
			"Seeds and Fertilizer Assistance",
			"Horticulture and Livestock"
	);

	private final GovernmentSchemeService schemeService;

	public SchemeController(GovernmentSchemeService schemeService) {
		this.schemeService = schemeService;
	}

	@GetMapping
	public String schemesAssistantPage(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@RequestParam(name = "q", defaultValue = "") String query,
			@RequestParam(name = "state", defaultValue = "") String state,
			@RequestParam(name = "category", defaultValue = "") String category,
			@RequestParam(name = "department", defaultValue = "") String department,
			@RequestParam(name = "crop", defaultValue = "") String crop,
			Model model) {
		Long farmerId = principal.getUserId();
		FarmerEligibilityProfileDto profile = schemeService.getFarmerEligibilityProfile(farmerId);

		model.addAttribute("profile", profile);
		model.addAttribute("schemes", schemeService.searchAndRecommendSchemes(
				farmerId, query, state, category, department, crop));
		model.addAttribute("applications", schemeService.getFarmerApplications(farmerId));
		model.addAttribute("documents", schemeService.getFarmerDocuments(farmerId));
		model.addAttribute("categories", SCHEME_CATEGORIES);
		model.addAttribute("applicationStatuses", SchemeApplicationStatus.values());
		model.addAttribute("q", query);
		model.addAttribute("stateFilter", state);
		model.addAttribute("categoryFilter", category);
		model.addAttribute("departmentFilter", department);
		model.addAttribute("cropFilter", crop);

		if (!model.containsAttribute("profileRequest")) {
			FarmerEligibilityProfileRequest req = new FarmerEligibilityProfileRequest();
			req.setState(profile.state() != null ? profile.state() : "Karnataka");
			req.setDistrict(profile.district());
			req.setVillage(profile.village());
			req.setLandholdingCategory(profile.landholdingCategory());
			req.setTotalLandAcres(profile.totalLandAcres());
			req.setOwnershipStatus(profile.ownershipStatus());
			req.setPrimaryFarmingActivity(profile.primaryFarmingActivity());
			req.setPrimaryCrops(profile.primaryCrops());
			req.setSocialCategory(profile.socialCategory());
			req.setAnnualIncomeRange(profile.annualIncomeRange());
			req.setIrrigationAvailable(profile.irrigationAvailable());
			req.setHasBankAccount(profile.hasBankAccount());
			req.setHasAadhaar(profile.hasAadhaar());
			req.setHasFruitsId(profile.hasFruitsId());
			model.addAttribute("profileRequest", req);
		}
		return "farmer/schemes";
	}

	@PostMapping("/profile")
	public String updateEligibilityProfile(
			@Valid @ModelAttribute("profileRequest") FarmerEligibilityProfileRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/farmer/schemes#eligibility-profile";
		}
		schemeService.updateFarmerEligibilityProfile(principal.getUserId(), request);
		redirectAttributes.addFlashAttribute("successMessage",
				"Farmer eligibility profile updated. Scheme recommendations refreshed.");
		return "redirect:/farmer/schemes";
	}

	@GetMapping("/{schemeId}")
	public String schemeDetail(
			@PathVariable("schemeId") Long schemeId,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			Model model) {
		SchemeDetailDto detail = schemeService.getSchemeDetailsForFarmer(principal.getUserId(), schemeId);
		model.addAttribute("scheme", detail);
		model.addAttribute("applicationStatuses", SchemeApplicationStatus.values());
		if (!model.containsAttribute("applicationRequest")) {
			SchemeApplicationRequest req = new SchemeApplicationRequest();
			if (detail.application() != null) {
				req.setStatus(detail.application().status());
				req.setReferenceNumber(detail.application().referenceNumber());
				req.setSubmissionDate(detail.application().submissionDate());
				req.setFollowUpDate(detail.application().followUpDate());
				req.setNotes(detail.application().notes());
			}
			model.addAttribute("applicationRequest", req);
		}
		return "farmer/scheme-detail";
	}

	@PostMapping("/{schemeId}/application")
	public String saveApplicationTracking(
			@PathVariable("schemeId") Long schemeId,
			@Valid @ModelAttribute("applicationRequest") SchemeApplicationRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/farmer/schemes/" + schemeId;
		}
		try {
			schemeService.saveOrUpdateApplication(principal.getUserId(), schemeId, request);
			redirectAttributes.addFlashAttribute("successMessage",
					"Application tracking saved locally. Apply via the official government link when ready.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/farmer/schemes/" + schemeId;
	}

	@PostMapping("/documents")
	public String uploadSupportingDocument(
			@RequestParam(name = "schemeId", required = false) Long schemeId,
			@RequestParam(name = "documentType") String documentType,
			@RequestParam(name = "documentLabel", required = false) String documentLabel,
			@RequestParam("file") MultipartFile file,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		try {
			schemeService.uploadSupportingDocument(
					principal.getUserId(), schemeId, documentType, documentLabel, file);
			redirectAttributes.addFlashAttribute("successMessage",
					"Document encrypted and saved in your private vault.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return schemeId != null
				? "redirect:/farmer/schemes/" + schemeId + "#scheme-documents"
				: "redirect:/farmer/schemes#documents-vault";
	}

	@GetMapping("/documents/{documentId}/download")
	public ResponseEntity<byte[]> downloadDocument(
			@PathVariable("documentId") Long documentId,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		AuthorizedDocument doc = schemeService.loadAuthorizedDocument(principal.getUserId(), documentId);
		HttpHeaders headers = new HttpHeaders();
		headers.setContentDisposition(ContentDisposition.attachment().filename(doc.originalFilename()).build());
		return ResponseEntity.ok()
				.headers(headers)
				.cacheControl(CacheControl.noStore().cachePrivate())
				.header("X-Content-Type-Options", "nosniff")
				.contentType(MediaType.parseMediaType(doc.contentType()))
				.body(doc.bytes());
	}

	@PostMapping("/documents/{documentId}/delete")
	public String deleteDocument(
			@PathVariable("documentId") Long documentId,
			@RequestParam(name = "schemeId", required = false) Long schemeId,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		schemeService.deleteFarmerDocument(principal.getUserId(), documentId);
		redirectAttributes.addFlashAttribute("successMessage", "Sensitive document securely deleted.");
		return schemeId != null
				? "redirect:/farmer/schemes/" + schemeId + "#scheme-documents"
				: "redirect:/farmer/schemes#documents-vault";
	}
}
