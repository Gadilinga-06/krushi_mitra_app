package com.krushimitra.dto;

public record TenantSummaryDto(
		Long id,
		String code,
		String name,
		String organizationType,
		String state,
		String district,
		String status,
		long userCount,
		long farmCount
) {
}
