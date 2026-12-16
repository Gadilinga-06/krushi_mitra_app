package com.krushimitra.integration;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.krushimitra.config.AppProperties;
import com.krushimitra.dto.ExternalWeatherDto;
import com.krushimitra.utils.DateTimeUtils;

import tools.jackson.databind.JsonNode;

/**
 * Open-Meteo weather adapter supporting both evaluation and paid commercial endpoints.
 * Disabled by default unless WEATHER_OPEN_METEO_ENABLED=true.
 * Commercial SaaS deployments require a paid Open-Meteo Commercial API plan and WEATHER_API_KEY.
 */
@Component
@Order(2)
public class OpenMeteoWeatherAdapter implements WeatherProviderAdapter {

	public static final String PROVIDER_CODE = "OPEN_METEO";

	private final AppProperties appProperties;
	private final ResilientHttpClientHelper httpHelper;

	public OpenMeteoWeatherAdapter(AppProperties appProperties, ResilientHttpClientHelper httpHelper) {
		this.appProperties = appProperties;
		this.httpHelper = httpHelper;
	}

	@Override
	public String getProviderCode() {
		return PROVIDER_CODE;
	}

	@Override
	public boolean isEnabled() {
		var cfg = appProperties.getIntegrations();
		return cfg.isOpenMeteoEnabled()
				&& ExternalCredentialSanitizer.sanitizeValue(cfg.getWeatherApiUrl()) != null;
	}

	@Override
	public List<ExternalWeatherDto> fetchWeather(
			String state, String district, BigDecimal latitude, BigDecimal longitude) {
		if (!isEnabled()) {
			return List.of();
		}
		var cfg = appProperties.getIntegrations();
		String baseUrl = ExternalCredentialSanitizer.sanitizeValue(cfg.getWeatherApiUrl());
		StringBuilder url = new StringBuilder(baseUrl)
				.append("?latitude=").append(latitude)
				.append("&longitude=").append(longitude)
				.append("&current=temperature_2m,relative_humidity_2m,precipitation,weather_code,wind_speed_10m,wind_direction_10m")
				.append("&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum,wind_speed_10m_max")
				.append("&forecast_days=7&timezone=Asia%2FKolkata");
		if (ExternalCredentialSanitizer.isUsableCredential(cfg.getWeatherApiKey())) {
			url.append("&apikey=").append(ExternalCredentialSanitizer.sanitizeValue(cfg.getWeatherApiKey()));
		}

		JsonNode payload = httpHelper.executeRequest(PROVIDER_CODE, "GET", baseUrl, () ->
				httpHelper.client().get()
						.uri(URI.create(url.toString()))
						.retrieve()
						.body(JsonNode.class)
		);
		return parseResponse(payload, state, district, latitude, longitude);
	}

	List<ExternalWeatherDto> parseResponse(
			JsonNode payload, String state, String district, BigDecimal latitude, BigDecimal longitude) {
		if (payload == null) {
			return List.of();
		}
		List<ExternalWeatherDto> records = new ArrayList<>();
		Instant now = Instant.now();
		LocalDate todayIst = DateTimeUtils.todayIst();
		String locationKey = (state + "_" + district).trim().toLowerCase().replaceAll("\\s+", "_");

		JsonNode current = payload.path("current");
		if (!current.isMissingNode() && current.hasNonNull("temperature_2m")) {
			BigDecimal temp = decimalOrNull(current.path("temperature_2m"));
			Integer humidity = current.hasNonNull("relative_humidity_2m")
					? current.get("relative_humidity_2m").asInt() : null;
			BigDecimal rain = decimalOrZero(current.path("precipitation"));
			BigDecimal wind = decimalOrNull(current.path("wind_speed_10m"));
			String windDir = current.hasNonNull("wind_direction_10m")
					? current.get("wind_direction_10m").asInt() + "°" : null;
			int code = current.path("weather_code").asInt(0);
			boolean heavyRainAlert = rain.compareTo(new BigDecimal("15.0")) >= 0 || code >= 95;
			String advisory = buildAgriAdvisory(rain, temp, code);

			records.add(new ExternalWeatherDto(
					locationKey, state, district, latitude, longitude,
					"OBSERVATION", now, todayIst, temp, null, null, humidity, rain, wind, windDir,
					describeWmoCode(code), advisory, heavyRainAlert,
					heavyRainAlert ? "ALERT" : null, PROVIDER_CODE, locationKey
			));
		}

		JsonNode daily = payload.path("daily");
		JsonNode times = daily.path("time");
		if (times.isArray()) {
			for (int i = 0; i < times.size(); i++) {
				LocalDate date = LocalDate.parse(times.get(i).asString());
				BigDecimal minT = decimalOrNull(daily.path("temperature_2m_min").path(i));
				BigDecimal maxT = decimalOrNull(daily.path("temperature_2m_max").path(i));
				BigDecimal rainSum = decimalOrZero(daily.path("precipitation_sum").path(i));
				BigDecimal windMax = decimalOrNull(daily.path("wind_speed_10m_max").path(i));
				int code = daily.path("weather_code").path(i).asInt(0);
				boolean rainAlert = rainSum.compareTo(new BigDecimal("35.0")) >= 0 || code >= 95;
				String advisory = rainAlert
						? "Heavy rainfall/thunderstorm forecast (" + rainSum + " mm). Ensure field drainage and postpone spraying."
						: buildAgriAdvisory(rainSum, maxT, code);

				records.add(new ExternalWeatherDto(
						locationKey, state, district, latitude, longitude,
						"FORECAST", now, date, maxT, minT, maxT, null, rainSum, windMax, null,
						describeWmoCode(code), advisory, rainAlert,
						rainAlert ? "HEAVY_RAIN" : null, PROVIDER_CODE, locationKey
				));
			}
		}
		return records;
	}

	private String buildAgriAdvisory(BigDecimal rainMm, BigDecimal tempC, int wmoCode) {
		if (wmoCode >= 95) {
			return "Thunderstorm activity possible. Avoid open-field work and postpone foliar spraying.";
		}
		if (rainMm != null && rainMm.compareTo(new BigDecimal("20.0")) >= 0) {
			return "Significant rainfall expected. Check bunds and clear field drainage channels.";
		}
		if (tempC != null && tempC.compareTo(new BigDecimal("38.0")) >= 0) {
			return "High heat expected. Irrigate during early morning or evening to reduce evaporation.";
		}
		return "Normal field conditions. Follow standard irrigation and crop monitoring schedule.";
	}

	private String describeWmoCode(int code) {
		if (code == 0) return "Clear Sky";
		if (code <= 3) return "Partly Cloudy";
		if (code == 45 || code == 48) return "Foggy";
		if (code >= 51 && code <= 67) return "Rain / Drizzle";
		if (code >= 80 && code <= 82) return "Rain Showers";
		if (code >= 95) return "Thunderstorm";
		return "Cloudy";
	}

	private BigDecimal decimalOrNull(JsonNode node) {
		if (node == null || node.isMissingNode() || node.isNull()) {
			return null;
		}
		return new BigDecimal(node.asString("0"));
	}

	private BigDecimal decimalOrZero(JsonNode node) {
		BigDecimal val = decimalOrNull(node);
		return val != null ? val : BigDecimal.ZERO;
	}
}
