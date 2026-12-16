package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record WeatherForecastItemDto(
		LocalDate forecastDate,
		String recordType,
		BigDecimal temperatureCelsius,
		BigDecimal minTempCelsius,
		BigDecimal maxTempCelsius,
		Integer humidityPercent,
		BigDecimal rainfallMm,
		BigDecimal windSpeedKmh,
		String windDirection,
		String weatherCondition,
		String advisoryMessage,
		boolean alert,
		String warningLevel,
		String sourceProvider,
		Instant recordedAt,
		Instant retrievedAt,
		String freshnessStatus
) {
}
