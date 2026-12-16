package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record ExternalWeatherDto(
		String locationKey,
		String state,
		String district,
		BigDecimal latitude,
		BigDecimal longitude,
		String recordType,
		Instant recordedAt,
		LocalDate forecastDate,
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
		String sourceIdentifier
) {
}
