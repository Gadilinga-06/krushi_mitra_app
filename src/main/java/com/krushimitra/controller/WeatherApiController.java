package com.krushimitra.controller;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.krushimitra.dto.ApiResponse;
import com.krushimitra.dto.WeatherDashboardDto;
import com.krushimitra.dto.WeatherForecastItemDto;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.WeatherIntegrationService;

@RestController
@RequestMapping("/api/farmer/weather")
@PreAuthorize("hasRole('FARMER')")
public class WeatherApiController {

	private final WeatherIntegrationService weatherIntegrationService;

	public WeatherApiController(WeatherIntegrationService weatherIntegrationService) {
		this.weatherIntegrationService = weatherIntegrationService;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<WeatherDashboardDto>> getWeather(
			@RequestParam(required = false) String state,
			@RequestParam(required = false) String district,
			@RequestParam(required = false) BigDecimal lat,
			@RequestParam(required = false) BigDecimal lon,
			@RequestParam(defaultValue = "false") boolean refresh,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		if (lat != null && (lat.compareTo(new BigDecimal("-90")) < 0 || lat.compareTo(new BigDecimal("90")) > 0)) {
			throw new BusinessValidationException("Invalid latitude.");
		}
		if (lon != null && (lon.compareTo(new BigDecimal("-180")) < 0 || lon.compareTo(new BigDecimal("180")) > 0)) {
			throw new BusinessValidationException("Invalid longitude.");
		}
		return ResponseEntity.ok(ApiResponse.ok(weatherIntegrationService.getFarmerWeather(
				principal.getUserId(), state, district, lat, lon, refresh)));
	}

	@GetMapping("/history")
	public ResponseEntity<ApiResponse<List<WeatherForecastItemDto>>> history(
			@RequestParam(required = false) String state,
			@RequestParam(required = false) String district,
			@AuthenticationPrincipal CustomUserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.ok(
				weatherIntegrationService.getWeatherHistory(principal.getUserId(), state, district)));
	}
}
