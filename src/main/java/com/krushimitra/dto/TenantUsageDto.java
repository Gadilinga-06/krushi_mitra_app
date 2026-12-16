package com.krushimitra.dto;

import java.time.LocalDate;

/**
 * SaaS tenant subscription, settings, and quota consumption snapshot.
 */
public record TenantUsageDto(
		Long tenantId,
		String tenantCode,
		String tenantName,
		String organizationType,
		String contactEmail,
		String contactPhone,
		String state,
		String district,
		String tenantStatus,
		Long subscriptionId,
		Long planId,
		String planCode,
		String planName,
		String subscriptionStatus,
		String billingCycle,
		LocalDate startDate,
		LocalDate endDate,
		boolean autoRenew,
		long activeFarmers,
		int maxFarmers,
		long activeAdvisors,
		int maxAdvisors,
		long totalFarms,
		int maxFarmsPerFarmer,
		long monthlyAiScans,
		int maxAiScansPerMonth,
		boolean voiceAssistantEnabled,
		String defaultLanguage,
		boolean weatherAlertsEnabled,
		boolean marketAlertsEnabled,
		String supportHelpline
) {
}
