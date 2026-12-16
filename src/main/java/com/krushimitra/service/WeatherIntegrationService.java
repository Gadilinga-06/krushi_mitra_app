package com.krushimitra.service;

import java.math.BigDecimal;
import java.util.List;

import com.krushimitra.dto.WeatherDashboardDto;
import com.krushimitra.dto.WeatherForecastItemDto;

public interface WeatherIntegrationService {

	int syncLocation(String state, String district, BigDecimal latitude, BigDecimal longitude);

	WeatherDashboardDto getFarmerWeather(
			Long farmerId,
			String stateOverride,
			String districtOverride,
			BigDecimal latitudeOverride,
			BigDecimal longitudeOverride,
			boolean forceRefresh
	);

	List<WeatherForecastItemDto> getWeatherHistory(
			Long farmerId,
			String stateOverride,
			String districtOverride
	);

	boolean isAnyProviderEnabled();
}
