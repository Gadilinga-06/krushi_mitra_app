package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record MarketPriceSummaryDto(
		String commodityName,
		String commodityNameKn,
		String marketName,
		String district,
		String state,
		BigDecimal minPrice,
		BigDecimal maxPrice,
		BigDecimal modalPrice,
		String unit,
		LocalDate priceDate,
		Instant sourceUpdatedAt
) {
}
