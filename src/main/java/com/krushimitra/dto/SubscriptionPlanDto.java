package com.krushimitra.dto;

import java.math.BigDecimal;

public record SubscriptionPlanDto(
		Long id,
		String code,
		String name,
		BigDecimal monthlyPrice,
		BigDecimal annualPrice,
		int maxFarmers,
		int maxAdvisors,
		boolean active
) {
}
