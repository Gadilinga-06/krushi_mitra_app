package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record WeatherSummaryDto(
		String district,
		String state,
		BigDecimal temperatureCelsius,
		Integer humidityPercent,
		BigDecimal rainfallMm,
		String weatherCondition,
		String advisoryMessage,
		Instant recordedAt,
		boolean alert
) {
}
