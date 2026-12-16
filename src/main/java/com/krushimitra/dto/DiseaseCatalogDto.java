package com.krushimitra.dto;

public record DiseaseCatalogDto(
		Long id,
		String diseaseCode,
		String cropName,
		String nameEn,
		String nameKn,
		String symptoms,
		String preventiveMeasures,
		String treatmentGuidance,
		String safetyPrecautions,
		String referenceSource,
		boolean active
) {
}
