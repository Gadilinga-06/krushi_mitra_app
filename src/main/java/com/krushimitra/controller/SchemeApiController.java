package com.krushimitra.controller;

import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.krushimitra.dto.ApiResponse;
import com.krushimitra.dto.FarmerEligibilityProfileDto;
import com.krushimitra.dto.FarmerEligibilityProfileRequest;
import com.krushimitra.dto.SchemeApplicationDto;
import com.krushimitra.dto.SchemeApplicationRequest;
import com.krushimitra.dto.SchemeCatalogSummaryDto;
import com.krushimitra.dto.SchemeDetailDto;
import com.krushimitra.dto.SchemeDocumentDto;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.GovernmentSchemeService;
import com.krushimitra.service.GovernmentSchemeService.AuthorizedDocument;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/farmer/schemes")
@PreAuthorize("hasRole('FARMER')")
public class SchemeApiController {

	private final GovernmentSchemeService schemeService;

	public SchemeApiController(GovernmentSchemeService schemeService) {
		this.schemeService = schemeService;
	}

	@GetMapping("/profile")
	public ResponseEntity<ApiResponse<FarmerEligibilityProfileDto>> getEligibilityProfile(
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				schemeService.getFarmerEligibilityProfile(principal.getUserId())));
	}

	@PostMapping("/profile")
	public ResponseEntity<ApiResponse<FarmerEligibilityProfileDto>> updateEligibilityProfile(
			@Valid @RequestBody FarmerEligibilityProfileRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Eligibility profile updated.",
				schemeService.updateFarmerEligibilityProfile(principal.getUserId(), request)));
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<SchemeCatalogSummaryDto>>> listAndFilterSchemes(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@RequestParam(name = "q", defaultValue = "") String query,
			@RequestParam(name = "state", defaultValue = "") String state,
			@RequestParam(name = "category", defaultValue = "") String category,
			@RequestParam(name = "department", defaultValue = "") String department,
			@RequestParam(name = "crop", defaultValue = "") String crop) {
		return ResponseEntity.ok(ApiResponse.ok(
				schemeService.searchAndRecommendSchemes(
						principal.getUserId(), query, state, category, department, crop)));
	}

	@GetMapping("/{schemeId}")
	public ResponseEntity<ApiResponse<SchemeDetailDto>> schemeDetail(
			@PathVariable("schemeId") Long schemeId,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				schemeService.getSchemeDetailsForFarmer(principal.getUserId(), schemeId)));
	}

	@GetMapping("/applications")
	public ResponseEntity<ApiResponse<List<SchemeApplicationDto>>> applications(
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				schemeService.getFarmerApplications(principal.getUserId())));
	}

	@PostMapping("/{schemeId}/application")
	public ResponseEntity<ApiResponse<SchemeApplicationDto>> trackApplication(
			@PathVariable("schemeId") Long schemeId,
			@Valid @RequestBody SchemeApplicationRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Application tracking saved.",
				schemeService.saveOrUpdateApplication(principal.getUserId(), schemeId, request)));
	}

	@GetMapping("/documents")
	public ResponseEntity<ApiResponse<List<SchemeDocumentDto>>> documents(
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				schemeService.getFarmerDocuments(principal.getUserId())));
	}

	@PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<ApiResponse<SchemeDocumentDto>> uploadDocument(
			@RequestParam(name = "schemeId", required = false) Long schemeId,
			@RequestParam(name = "documentType") String documentType,
			@RequestParam(name = "documentLabel", required = false) String documentLabel,
			@RequestParam("file") MultipartFile file,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Sensitive document encrypted and stored.",
				schemeService.uploadSupportingDocument(
						principal.getUserId(), schemeId, documentType, documentLabel, file)));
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

	@DeleteMapping("/documents/{documentId}")
	public ResponseEntity<ApiResponse<Void>> deleteDocument(
			@PathVariable("documentId") Long documentId,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		schemeService.deleteFarmerDocument(principal.getUserId(), documentId);
		return ResponseEntity.ok(ApiResponse.ok("Document securely deleted.", null));
	}
}
