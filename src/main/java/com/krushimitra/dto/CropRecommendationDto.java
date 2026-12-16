package com.krushimitra.dto;

import java.util.List;

/**
 * Explainable crop suitability recommendation entry for a farmer.
 */
public record CropRecommendationDto(
		Long cropId,
		String nameEn,
		String nameKn,
		String category,
		String season,
		int durationDays,
		String waterRequirement,
		String suitableSoilTypes,
		Integer minTempCelsius,
		Integer maxTempCelsius,
		int matchScore,
		String matchLevel,
		List<String> reasons,
		String fertilizerGuidance,
		String irrigationGuidance
) {
}
