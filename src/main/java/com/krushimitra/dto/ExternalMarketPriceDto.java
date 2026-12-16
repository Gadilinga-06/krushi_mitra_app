package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record ExternalMarketPriceDto(
		String state,
		String district,
		String marketName,
		String commodityName,
		String variety,
		String grade,
		LocalDate priceDate,
		BigDecimal minPrice,
		BigDecimal maxPrice,
		BigDecimal modalPrice,
		BigDecimal arrivalQuantity,
		String originalUnit,
		String dataSource,
		Instant sourceUpdatedAt
) {
}
