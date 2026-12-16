package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record DiseaseIdentificationResultDto(
		Long id,
		String cropName,
		String farmName,
		String fieldName,
		String detectedCropName,
		String predictedCondition,
		String predictedConditionKn,
		BigDecimal confidenceScore,
		BigDecimal healthyProbability,
		String imageQualityStatus,
		List<DiseaseDiagnosisCandidate> candidates,
		String symptomsNotes,
		String possibleCauses,
		String preventiveMeasures,
		String cropManagementGuidance,
		String treatmentGuidance,
		String safetyPrecautions,
		String referenceSource,
		String disclaimerText,
		boolean expertConsultationRecommended,
		String aiProvider,
		String aiModelVersion,
		String status,
		String advisorNotes,
		String finalGuidance,
		boolean advisorReviewRequested,
		boolean additionalPhotoRequested,
		Instant createdAt,
		Instant reviewedAt,
		String imageUrl
) {
}
