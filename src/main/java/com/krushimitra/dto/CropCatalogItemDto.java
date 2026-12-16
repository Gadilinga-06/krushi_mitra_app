package com.krushimitra.dto;

public record CropCatalogItemDto(
		Long id,
		String nameEn,
		String nameKn,
		String category,
		String season,
		int durationDays,
		String suitableSoilTypes,
		String waterRequirement,
		Integer minTempCelsius,
		Integer maxTempCelsius,
		String description,
		String fertilizerGuidance,
		String irrigationGuidance,
		String guidanceSource
) {
}
