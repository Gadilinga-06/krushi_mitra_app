package com.krushimitra.dto;

public record AdvisorDashboardStatsDto(
		long totalQueries,
		long pendingQueries,
		long resolvedQueries,
		long assignedFarmersCount,
		boolean availableForConsultation,
		String availabilityNote
) {
}
