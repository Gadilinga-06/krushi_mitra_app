package com.krushimitra.dto;

import java.util.List;

import com.krushimitra.constants.EligibilityStatus;

public record SchemeEligibilityEvaluationDto(
		EligibilityStatus status,
		String statusLabel,
		String badgeClass,
		List<String> matchedReasons,
		List<String> mismatchReasons,
		List<String> missingInformation,
		int suitabilityScore,
		String disclaimer
) {
}
