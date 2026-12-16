package com.krushimitra.dto;

import java.time.LocalDate;

public record SubscriptionSummaryDto(
		Long id,
		Long tenantId,
		String tenantName,
		String planName,
		String status,
		String billingCycle,
		LocalDate startDate,
		LocalDate endDate,
		boolean autoRenew
) {
}
