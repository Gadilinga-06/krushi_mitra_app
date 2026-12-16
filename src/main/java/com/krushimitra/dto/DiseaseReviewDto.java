package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record DiseaseReviewDto(
		Long id,
		String farmerName,
		String cropName,
		String predictedCondition,
		BigDecimal confidenceScore,
		String aiProvider,
		String symptomsNotes,
		String advisorNotes,
		String finalGuidance,
		String status,
		boolean advisorReviewRequested,
		boolean additionalPhotoRequested,
		boolean imageAvailable,
		Instant createdAt
) {
}
