package com.krushimitra.dto;

import java.math.BigDecimal;

/**
 * Detailed subscription plan view including usage limits and feature flags.
 */
public record SubscriptionPlanDetailDto(
		Long id,
		String code,
		String name,
		String description,
		BigDecimal monthlyPrice,
		BigDecimal annualPrice,
		int maxFarmers,
		int maxAdvisors,
		int maxFarmsPerFarmer,
		int maxAiScansPerMonth,
		boolean voiceAssistantEnabled,
		boolean active
) {
}
