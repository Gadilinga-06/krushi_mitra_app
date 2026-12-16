package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record MarketPriceDetailDto(
		Long id,
		String state,
		String district,
		Long marketId,
		String marketName,
		String commodityName,
		String commodityNameKn,
		String variety,
		String grade,
		LocalDate priceDate,
		BigDecimal minPrice,
		BigDecimal maxPrice,
		BigDecimal modalPrice,
		BigDecimal arrivalQuantity,
		String originalUnit,
		String normalizedUnit,
		String dataSource,
		Instant sourceUpdatedAt,
		Instant retrievedAt,
		String freshnessStatus,
		boolean stale
) {
}
