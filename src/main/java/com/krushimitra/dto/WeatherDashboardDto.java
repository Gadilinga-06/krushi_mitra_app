package com.krushimitra.dto;

import java.util.List;

public record WeatherDashboardDto(
		String state,
		String district,
		boolean available,
		boolean providerEnabled,
		String statusMessage,
		String sourceProvider,
		String freshnessStatus,
		WeatherForecastItemDto currentObservation,
		List<WeatherForecastItemDto> sevenDayForecast,
		List<WeatherForecastItemDto> warnings
) {
}
