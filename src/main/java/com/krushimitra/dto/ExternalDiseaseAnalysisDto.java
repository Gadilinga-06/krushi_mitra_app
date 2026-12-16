package com.krushimitra.dto;

import java.math.BigDecimal;
import java.util.List;

public record ExternalDiseaseAnalysisDto(
		String providerCode,
		String modelVersion,
		boolean plantDetected,
		boolean imageQualityOk,
		String detectedCropName,
		BigDecimal healthyProbabilityPercent,
		List<DiseaseDiagnosisCandidate> candidates,
		boolean inconclusive,
		String statusMessage
) {
}
