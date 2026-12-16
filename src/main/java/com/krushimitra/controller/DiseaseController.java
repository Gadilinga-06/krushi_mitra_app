package com.krushimitra.controller;

import java.util.List;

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
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.krushimitra.dto.DiseaseIdentificationResultDto;
import com.krushimitra.dto.DiseaseUploadRequest;
import com.krushimitra.dto.FarmSummaryDto;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.CropManagementService;
import com.krushimitra.service.DiseaseIdentificationService;
import com.krushimitra.service.DiseaseIdentificationService.AuthorizedImage;
import com.krushimitra.service.FarmManagementService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/farmer")
@PreAuthorize("hasRole('FARMER')")
public class DiseaseController {

	private final DiseaseIdentificationService diseaseIdentificationService;
	private final FarmManagementService farmManagementService;
	private final CropManagementService cropManagementService;

	public DiseaseController(
			DiseaseIdentificationService diseaseIdentificationService,
			FarmManagementService farmManagementService,
			CropManagementService cropManagementService) {
		this.diseaseIdentificationService = diseaseIdentificationService;
		this.farmManagementService = farmManagementService;
		this.cropManagementService = cropManagementService;
	}

	@GetMapping("/diseases")
	public String diseaseUploadPage(@AuthenticationPrincipal CustomUserPrincipal principal, Model model) {
		Long farmerId = principal.getUserId();
		List<FarmSummaryDto> farms = farmManagementService.getFarmerFarms(farmerId, false);
		List<FieldOption> fields = farms.stream()
				.flatMap(farm -> farmManagementService.getFarmDetails(farmerId, farm.id()).fields().stream()
						.filter(field -> !field.archived())
						.map(field -> new FieldOption(field.id(), farm.id(), farm.name() + " — " + field.name())))
				.toList();

		model.addAttribute("crops", cropManagementService.getActiveCropCatalogue());
		model.addAttribute("farms", farms);
		model.addAttribute("fields", fields);
		model.addAttribute("history", diseaseIdentificationService.getFarmerDiseaseHistory(farmerId));
		model.addAttribute("catalogue", diseaseIdentificationService.getActiveDiseaseCatalogue());
		model.addAttribute("aiSettings", diseaseIdentificationService.getAiProviderSettings());
		if (!model.containsAttribute("diseaseUploadRequest")) {
			model.addAttribute("diseaseUploadRequest", new DiseaseUploadRequest());
		}
		return "farmer/diseases";
	}

	@PostMapping("/diseases/identify")
	public String identifyDisease(
			@RequestParam("image") MultipartFile imageFile,
			@Valid @ModelAttribute("diseaseUploadRequest") DiseaseUploadRequest request,
			BindingResult bindingResult,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			redirectAttributes.addFlashAttribute("errorMessage", bindingResult.getFieldErrors().get(0).getDefaultMessage());
			return "redirect:/farmer/diseases";
		}
		try {
			DiseaseIdentificationResultDto result = diseaseIdentificationService.submitForIdentification(
					principal.getUserId(), imageFile, request);
			redirectAttributes.addFlashAttribute("successMessage",
					"Leaf photo saved and processed (" + result.status() + ").");
			return "redirect:/farmer/diseases/" + result.id();
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
			return "redirect:/farmer/diseases";
		}
	}

	@GetMapping("/diseases/{recordId}")
	public String viewDiseaseRecord(
			@PathVariable("recordId") Long recordId,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			Model model) {
		DiseaseIdentificationResultDto record = diseaseIdentificationService.getFarmerDiseaseRecord(
				principal.getUserId(), recordId);
		model.addAttribute("record", record);
		return "farmer/disease-detail";
	}

	@PostMapping("/diseases/{recordId}/request-review")
	public String requestAdvisorReview(
			@PathVariable("recordId") Long recordId,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			RedirectAttributes redirectAttributes) {
		try {
			diseaseIdentificationService.requestAdvisorReview(principal.getUserId(), recordId);
			redirectAttributes.addFlashAttribute("successMessage",
					"Advisor review requested. An agriculture advisor will review your crop image.");
		} catch (BusinessValidationException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/farmer/diseases/" + recordId;
	}

	@GetMapping("/disease-images/{recordId}")
	public ResponseEntity<byte[]> viewFarmerDiseaseImage(
			@PathVariable("recordId") Long recordId,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		AuthorizedImage image = diseaseIdentificationService.loadAuthorizedImageForFarmer(
				principal.getUserId(), recordId);
		return ResponseEntity.ok()
				.cacheControl(CacheControl.noStore().cachePrivate())
				.header("X-Content-Type-Options", "nosniff")
				.contentType(MediaType.parseMediaType(image.contentType()))
				.body(image.bytes());
	}

	public record FieldOption(Long id, Long farmId, String label) {
	}
}
