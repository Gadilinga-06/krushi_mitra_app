package com.krushimitra.controller;

import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.krushimitra.dto.ApiResponse;
import com.krushimitra.dto.DiseaseCatalogDto;
import com.krushimitra.dto.DiseaseIdentificationResultDto;
import com.krushimitra.dto.DiseaseUploadRequest;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.DiseaseIdentificationService;
import com.krushimitra.service.DiseaseIdentificationService.AuthorizedImage;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/farmer/diseases")
@PreAuthorize("hasRole('FARMER')")
public class DiseaseApiController {

	private final DiseaseIdentificationService diseaseIdentificationService;

	public DiseaseApiController(DiseaseIdentificationService diseaseIdentificationService) {
		this.diseaseIdentificationService = diseaseIdentificationService;
	}

	@PostMapping(value = "/identify", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<ApiResponse<DiseaseIdentificationResultDto>> identify(
			@RequestParam("image") MultipartFile imageFile,
			@Valid @ModelAttribute DiseaseUploadRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		DiseaseIdentificationResultDto result = diseaseIdentificationService.submitForIdentification(
				principal.getUserId(), imageFile, request);
		return ResponseEntity.ok(ApiResponse.ok("Leaf image processed.", result));
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<DiseaseIdentificationResultDto>>> history(
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				diseaseIdentificationService.getFarmerDiseaseHistory(principal.getUserId())));
	}

	@GetMapping("/{recordId}")
	public ResponseEntity<ApiResponse<DiseaseIdentificationResultDto>> detail(
			@PathVariable("recordId") Long recordId,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				diseaseIdentificationService.getFarmerDiseaseRecord(principal.getUserId(), recordId)));
	}

	@PostMapping("/{recordId}/request-review")
	public ResponseEntity<ApiResponse<DiseaseIdentificationResultDto>> requestReview(
			@PathVariable("recordId") Long recordId,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Advisor review requested.",
				diseaseIdentificationService.requestAdvisorReview(principal.getUserId(), recordId)));
	}

	@GetMapping("/{recordId}/image")
	public ResponseEntity<byte[]> image(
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

	@GetMapping("/catalogue")
	public ResponseEntity<ApiResponse<List<DiseaseCatalogDto>>> catalogue() {
		return ResponseEntity.ok(ApiResponse.ok(
				diseaseIdentificationService.getActiveDiseaseCatalogue()));
	}
}
