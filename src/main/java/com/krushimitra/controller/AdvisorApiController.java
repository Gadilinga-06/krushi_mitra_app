package com.krushimitra.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.krushimitra.dto.AdvisorArticleDto;
import com.krushimitra.dto.AdvisorArticleRequest;
import com.krushimitra.dto.AdvisorAvailabilityRequest;
import com.krushimitra.dto.AdvisorDashboardStatsDto;
import com.krushimitra.dto.AdvisorQueryDto;
import com.krushimitra.dto.AdvisorQueryReplyRequest;
import com.krushimitra.dto.ApiResponse;
import com.krushimitra.dto.AssignedFarmerDto;
import com.krushimitra.dto.DiseaseGuidanceRequest;
import com.krushimitra.dto.DiseaseReviewDto;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.AdvisorDashboardService;
import com.krushimitra.service.DiseaseIdentificationService;
import com.krushimitra.service.DiseaseIdentificationService.AuthorizedImage;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/advisor")
@PreAuthorize("hasRole('ADVISOR')")
public class AdvisorApiController {

	private final AdvisorDashboardService advisorDashboardService;
	private final DiseaseIdentificationService diseaseIdentificationService;

	public AdvisorApiController(AdvisorDashboardService advisorDashboardService) {
		this(advisorDashboardService, null);
	}

	@Autowired
	public AdvisorApiController(
			AdvisorDashboardService advisorDashboardService,
			DiseaseIdentificationService diseaseIdentificationService) {
		this.advisorDashboardService = advisorDashboardService;
		this.diseaseIdentificationService = diseaseIdentificationService;
	}

	@GetMapping("/stats")
	public ResponseEntity<ApiResponse<AdvisorDashboardStatsDto>> stats(
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(advisorDashboardService.getStats(principal.getUserId())));
	}

	@GetMapping("/queries")
	public ResponseEntity<ApiResponse<Page<AdvisorQueryDto>>> queries(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@RequestParam(defaultValue = "") String status,
			@RequestParam(defaultValue = "") String search,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size) {
		return ResponseEntity.ok(ApiResponse.ok(
				advisorDashboardService.searchQueries(principal.getUserId(), status, search, page, size)));
	}

	@PostMapping("/queries/{queryId}/reply")
	public ResponseEntity<ApiResponse<AdvisorQueryDto>> reply(
			@PathVariable Long queryId,
			@Valid @RequestBody AdvisorQueryReplyRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Reply saved.",
				advisorDashboardService.replyToQuery(principal.getUserId(), queryId, request)));
	}

	@GetMapping("/diseases")
	public ResponseEntity<ApiResponse<Page<DiseaseReviewDto>>> diseases(
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size) {
		return ResponseEntity.ok(ApiResponse.ok(
				advisorDashboardService.getDiseaseRecordsForReview(page, size)));
	}

	@PostMapping("/diseases/{recordId}/guidance")
	public ResponseEntity<ApiResponse<DiseaseReviewDto>> addDiseaseGuidance(
			@PathVariable Long recordId,
			@Valid @RequestBody DiseaseGuidanceRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				"Disease guidance saved.",
				advisorDashboardService.addDiseaseGuidance(principal.getUserId(), recordId, request)));
	}

	@GetMapping("/disease-images/{recordId}")
	public ResponseEntity<byte[]> viewFarmerDiseaseImage(
			@PathVariable Long recordId,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		AuthorizedImage image = diseaseIdentificationService.loadAuthorizedImageForAdvisor(
				principal.getUserId(), recordId);
		return ResponseEntity.ok()
				.cacheControl(CacheControl.noStore().cachePrivate())
				.header("X-Content-Type-Options", "nosniff")
				.contentType(MediaType.parseMediaType(image.contentType()))
				.body(image.bytes());
	}

	@GetMapping("/articles")
	public ResponseEntity<ApiResponse<Page<AdvisorArticleDto>>> articles(
			@AuthenticationPrincipal CustomUserPrincipal principal,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "10") int size) {
		return ResponseEntity.ok(ApiResponse.ok(
				advisorDashboardService.getMyArticles(principal.getUserId(), page, size)));
	}

	@PostMapping("/articles")
	public ResponseEntity<ApiResponse<AdvisorArticleDto>> publishArticle(
			@Valid @RequestBody AdvisorArticleRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(
				"Article published.",
				advisorDashboardService.publishArticle(principal.getUserId(), request)));
	}

	@PostMapping("/availability")
	public ResponseEntity<ApiResponse<Void>> updateAvailability(
			@Valid @RequestBody AdvisorAvailabilityRequest request,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		advisorDashboardService.updateAvailability(principal.getUserId(), request);
		return ResponseEntity.ok(ApiResponse.ok("Availability updated.", null));
	}

	@GetMapping("/farmers")
	public ResponseEntity<ApiResponse<List<AssignedFarmerDto>>> assignedFarmers(
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				advisorDashboardService.getAssignedFarmers(principal.getUserId())));
	}
}
