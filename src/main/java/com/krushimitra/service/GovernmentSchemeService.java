package com.krushimitra.service;

import java.util.List;

import org.springframework.web.multipart.MultipartFile;

import com.krushimitra.dto.FarmerEligibilityProfileDto;
import com.krushimitra.dto.FarmerEligibilityProfileRequest;
import com.krushimitra.dto.GovernmentSchemeRequest;
import com.krushimitra.dto.SchemeApplicationDto;
import com.krushimitra.dto.SchemeApplicationRequest;
import com.krushimitra.dto.SchemeCatalogSummaryDto;
import com.krushimitra.dto.SchemeCompletenessStatsDto;
import com.krushimitra.dto.SchemeDetailDto;
import com.krushimitra.dto.SchemeDocumentDto;

public interface GovernmentSchemeService {

	FarmerEligibilityProfileDto getFarmerEligibilityProfile(Long farmerId);

	FarmerEligibilityProfileDto updateFarmerEligibilityProfile(Long farmerId, FarmerEligibilityProfileRequest request);

	List<SchemeCatalogSummaryDto> searchAndRecommendSchemes(
			Long farmerId,
			String query,
			String state,
			String category,
			String department,
			String crop
	);

	SchemeDetailDto getSchemeDetailsForFarmer(Long farmerId, Long schemeId);

	List<SchemeApplicationDto> getFarmerApplications(Long farmerId);

	SchemeApplicationDto saveOrUpdateApplication(Long farmerId, Long schemeId, SchemeApplicationRequest request);

	List<SchemeDocumentDto> getFarmerDocuments(Long farmerId);

	SchemeDocumentDto uploadSupportingDocument(
			Long farmerId,
			Long schemeId,
			String documentType,
			String documentLabel,
			MultipartFile file
	);

	AuthorizedDocument loadAuthorizedDocument(Long farmerId, Long documentId);

	void deleteFarmerDocument(Long farmerId, Long documentId);

	// Admin management
	List<SchemeCatalogSummaryDto> getAllSchemesForAdmin();

	GovernmentSchemeRequest getSchemeFormForAdminEdit(Long schemeId);

	SchemeCompletenessStatsDto getSchemeCompletenessStats();

	SchemeCatalogSummaryDto createOrUpdateSchemeByAdmin(Long schemeId, GovernmentSchemeRequest request, Long adminUserId);

	void updateSchemeStatusByAdmin(Long schemeId, String schemeStatus, boolean active, Long adminUserId);

	boolean isExternalSchemeSyncEnabled();

	int syncFromMyScheme(String stateFilter, Long adminUserId);

	record AuthorizedDocument(byte[] bytes, String contentType, String originalFilename) {
	}
}
