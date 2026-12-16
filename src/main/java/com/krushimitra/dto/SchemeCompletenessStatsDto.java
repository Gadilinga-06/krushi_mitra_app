package com.krushimitra.dto;

public record SchemeCompletenessStatsDto(
		long totalSchemes,
		long activeSchemes,
		long verifiedEligibilitySchemes,
		long schemesWithKannadaTranslation,
		long schemesNeedingReverification
) {
}
