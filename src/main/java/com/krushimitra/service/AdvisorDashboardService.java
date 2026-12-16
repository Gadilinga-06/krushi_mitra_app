package com.krushimitra.service;

import java.util.List;

import org.springframework.data.domain.Page;

import com.krushimitra.dto.AdvisorArticleDto;
import com.krushimitra.dto.AdvisorArticleRequest;
import com.krushimitra.dto.AdvisorAvailabilityRequest;
import com.krushimitra.dto.AdvisorDashboardStatsDto;
import com.krushimitra.dto.AdvisorQueryDto;
import com.krushimitra.dto.AdvisorQueryReplyRequest;
import com.krushimitra.dto.AssignedFarmerDto;
import com.krushimitra.dto.DiseaseGuidanceRequest;
import com.krushimitra.dto.DiseaseReviewDto;

public interface AdvisorDashboardService {

	AdvisorDashboardStatsDto getStats(Long advisorId);

	Page<AdvisorQueryDto> searchQueries(Long advisorId, String status, String search, int page, int size);

	AdvisorQueryDto replyToQuery(Long advisorId, Long queryId, AdvisorQueryReplyRequest request);

	Page<DiseaseReviewDto> getDiseaseRecordsForReview(int page, int size);

	DiseaseReviewDto addDiseaseGuidance(Long advisorId, Long recordId, DiseaseGuidanceRequest request);

	Page<AdvisorArticleDto> getMyArticles(Long advisorId, int page, int size);

	AdvisorArticleDto publishArticle(Long advisorId, AdvisorArticleRequest request);

	void updateAvailability(Long advisorId, AdvisorAvailabilityRequest request);

	List<AssignedFarmerDto> getAssignedFarmers(Long advisorId);
}
