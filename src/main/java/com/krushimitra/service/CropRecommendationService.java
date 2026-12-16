package com.krushimitra.service;

import com.krushimitra.dto.CropRecommendationResponseDto;

/**
 * Agronomic crop recommendation engine matching farmer soil, irrigation, season, and local weather.
 */
public interface CropRecommendationService {

	CropRecommendationResponseDto getRecommendations(
			Long farmerId,
			String seasonOverride,
			String soilOverride,
			Boolean irrigationOverride
	);
}
