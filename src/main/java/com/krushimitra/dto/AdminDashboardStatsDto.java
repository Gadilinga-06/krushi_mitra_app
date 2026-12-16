package com.krushimitra.dto;

public record AdminDashboardStatsDto(
		long totalFarmers,
		long totalAdvisors,
		long totalTenants,
		long activeSubscriptions,
		long pendingAdvisors,
		long suspendedAccounts
) {
}
