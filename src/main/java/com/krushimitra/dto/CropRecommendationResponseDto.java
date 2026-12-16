package com.krushimitra.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Crop recommendation context + ranked crop suggestions.
 */
public record CropRecommendationResponseDto(
		String seasonUsed,
		String soilTypeUsed,
		boolean irrigationAvailable,
		String locationLabel,
		BigDecimal observedTempCelsius,
		List<CropRecommendationDto> recommendations
) {
}
