package com.krushimitra.controller;

import java.math.BigDecimal;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.security.CustomUserPrincipal;
import com.krushimitra.service.WeatherIntegrationService;
import com.krushimitra.utils.IndianDistrictGeoRegistry;

@Controller
@RequestMapping("/farmer/weather")
@PreAuthorize("hasRole('FARMER')")
public class WeatherController {

	private final WeatherIntegrationService weatherIntegrationService;

	public WeatherController(WeatherIntegrationService weatherIntegrationService) {
		this.weatherIntegrationService = weatherIntegrationService;
	}

	@GetMapping
	public String weatherPage(
			@RequestParam(required = false) String state,
			@RequestParam(required = false) String district,
			@RequestParam(required = false) BigDecimal lat,
			@RequestParam(required = false) BigDecimal lon,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			Model model) {
		validateCoordinates(lat, lon);
		model.addAttribute("weatherData", weatherIntegrationService.getFarmerWeather(
				principal.getUserId(), state, district, lat, lon, false));
		model.addAttribute("supportedDistricts", IndianDistrictGeoRegistry.allSupportedDistricts());
		return "farmer/weather";
	}

	@PostMapping("/refresh")
	public String refreshWeather(
			@RequestParam(required = false) String state,
			@RequestParam(required = false) String district,
			@RequestParam(required = false) BigDecimal lat,
			@RequestParam(required = false) BigDecimal lon,
			@AuthenticationPrincipal CustomUserPrincipal principal,
			Model model) {
		validateCoordinates(lat, lon);
		model.addAttribute("weatherData", weatherIntegrationService.getFarmerWeather(
				principal.getUserId(), state, district, lat, lon, true));
		model.addAttribute("supportedDistricts", IndianDistrictGeoRegistry.allSupportedDistricts());
		return "farmer/weather";
	}

	private void validateCoordinates(BigDecimal lat, BigDecimal lon) {
		if (lat != null && (lat.compareTo(new BigDecimal("-90")) < 0 || lat.compareTo(new BigDecimal("90")) > 0)) {
			throw new BusinessValidationException("Latitude must be between -90 and 90.");
		}
		if (lon != null && (lon.compareTo(new BigDecimal("-180")) < 0 || lon.compareTo(new BigDecimal("180")) > 0)) {
			throw new BusinessValidationException("Longitude must be between -180 and 180.");
		}
	}
}
