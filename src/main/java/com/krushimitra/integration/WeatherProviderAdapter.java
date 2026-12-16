package com.krushimitra.integration;

import java.math.BigDecimal;
import java.util.List;

import com.krushimitra.dto.ExternalWeatherDto;

public interface WeatherProviderAdapter {

	String getProviderCode();

	boolean isEnabled();

	List<ExternalWeatherDto> fetchWeather(String state, String district, BigDecimal latitude, BigDecimal longitude);
}
