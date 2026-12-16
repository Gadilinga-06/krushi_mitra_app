package com.krushimitra.dto;

import java.math.BigDecimal;
import java.util.List;

public record FarmerEligibilityProfileDto(
		String state,
		String district,
		String village,
		String landholdingCategory,
		BigDecimal totalLandAcres,
		BigDecimal derivedFarmAcres,
		String ownershipStatus,
		String primaryFarmingActivity,
		String primaryCrops,
		List<String> activeFarmCrops,
		String socialCategory,
		String annualIncomeRange,
		Boolean irrigationAvailable,
		Boolean hasBankAccount,
		Boolean hasAadhaar,
		Boolean hasFruitsId,
		List<String> missingFieldsSummary
) {
}
