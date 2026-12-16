package com.krushimitra.dto;

import java.math.BigDecimal;

public record FarmSummaryDto(
		Long id,
		String name,
		String addressLine,
		String village,
		String taluk,
		String district,
		String state,
		String pincode,
		BigDecimal latitude,
		BigDecimal longitude,
		BigDecimal totalAreaAcres,
		String areaUnit,
		String soilType,
		String ownershipType,
		String waterSource,
		boolean archived,
		long fieldCount
) {
}
