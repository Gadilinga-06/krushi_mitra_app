package com.krushimitra.dto;

import java.math.BigDecimal;

/**
 * Complete farmer account and agronomic profile view.
 */
public record FarmerProfileDto(
		Long userId,
		String fullName,
		String mobileNumber,
		String email,
		String preferredLanguage,
		String village,
		String taluk,
		String district,
		String state,
		String pincode,
		BigDecimal totalLandAcres,
		String landholdingCategory,
		String ownershipStatus,
		String primaryFarmingActivity,
		String primaryCrops,
		String socialCategory,
		String annualIncomeRange,
		Integer farmingExperienceYears,
		String primarySoilType,
		boolean irrigationAccess,
		Boolean hasBankAccount,
		Boolean hasAadhaar,
		Boolean hasFruitsId,
		boolean kycVerified
) {
}
