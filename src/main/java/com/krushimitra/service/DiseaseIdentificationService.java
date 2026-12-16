package com.krushimitra.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.web.multipart.MultipartFile;

import com.krushimitra.dto.AiProviderSettingsDto;
import com.krushimitra.dto.AiProviderSettingsRequest;
import com.krushimitra.dto.DiseaseCatalogDto;
import com.krushimitra.dto.DiseaseCatalogRequest;
import com.krushimitra.dto.DiseaseIdentificationResultDto;
import com.krushimitra.dto.DiseaseUploadRequest;

public interface DiseaseIdentificationService {

	DiseaseIdentificationResultDto submitForIdentification(
			Long farmerId,
			MultipartFile imageFile,
			DiseaseUploadRequest request
	);

	List<DiseaseIdentificationResultDto> getFarmerDiseaseHistory(Long farmerId);

	DiseaseIdentificationResultDto getFarmerDiseaseRecord(Long farmerId, Long recordId);

	DiseaseIdentificationResultDto requestAdvisorReview(Long farmerId, Long recordId);

	AuthorizedImage loadAuthorizedImageForFarmer(Long farmerId, Long recordId);

	AuthorizedImage loadAuthorizedImageForAdvisor(Long advisorId, Long recordId);

	List<DiseaseCatalogDto> getActiveDiseaseCatalogue();

	Page<DiseaseCatalogDto> getManageableDiseaseCatalogue(int page, int size);

	DiseaseCatalogDto createDiseaseCatalogEntry(DiseaseCatalogRequest request, Long adminUserId);

	AiProviderSettingsDto getAiProviderSettings();

	AiProviderSettingsDto updateAiProviderSettings(AiProviderSettingsRequest request, Long adminUserId);

	record AuthorizedImage(byte[] bytes, String contentType) {
	}
}
