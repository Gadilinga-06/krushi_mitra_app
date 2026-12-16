package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record MarketPriceAlertDto(
		Long id,
		String commodityName,
		Long marketLocationId,
		String marketNameLabel,
		String conditionType,
		BigDecimal targetPrice,
		boolean active,
		Instant lastTriggeredAt,
		BigDecimal lastTriggeredPrice
) {
}
