package com.krushimitra.integration;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;

import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.krushimitra.config.AppProperties;
import com.krushimitra.dto.ExternalWeatherDto;
import com.krushimitra.exception.ExternalApiException;
import com.krushimitra.exception.ExternalApiException.ErrorCategory;
import com.krushimitra.utils.DateTimeUtils;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * India Meteorological Department (IMD) API integration adapter (api.imd.gov.in).
 * Disabled by default until official registration, static IP whitelisting,
 * and commercial/institutional dissemination permissions are granted.
 * Caches bearer JWT safely with expiration tracking and thread-safe refresh.
 */
@Component
@Order(1)
public class ImdWeatherAdapter implements WeatherProviderAdapter {

	public static final String PROVIDER_CODE = "IMD_GOV_IN";
	private static final long EXPIRY_SKEW_SECONDS = 60L;

	private final AppProperties appProperties;
	private final ResilientHttpClientHelper httpHelper;
	private final ObjectMapper objectMapper = new ObjectMapper();
	private final AtomicReference<CachedToken> cachedToken = new AtomicReference<>();
	private final ReentrantLock authLock = new ReentrantLock();

	public ImdWeatherAdapter(AppProperties appProperties, ResilientHttpClientHelper httpHelper) {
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
		return cfg.isImdEnabled()
				&& ExternalCredentialSanitizer.sanitizeValue(cfg.getImdBaseUrl()) != null
				&& ExternalCredentialSanitizer.isUsableCredential(cfg.getImdEmail())
				&& ExternalCredentialSanitizer.isUsableCredential(cfg.getImdPassword())
				&& ExternalCredentialSanitizer.isUsableCredential(cfg.getImdApiKey());
	}

	@Override
	public List<ExternalWeatherDto> fetchWeather(
			String state, String district, BigDecimal latitude, BigDecimal longitude) {
		if (!isEnabled()) {
			return List.of();
		}
		var cfg = appProperties.getIntegrations();
		String baseUrl = ExternalCredentialSanitizer.sanitizeValue(cfg.getImdBaseUrl());
		String apiKey = ExternalCredentialSanitizer.sanitizeValue(cfg.getImdApiKey());
		String forecastUrl = baseUrl + "/api/v1/cityforecast";

		String jwt = getOrRefreshToken(false);
		try {
			JsonNode payload = callForecast(forecastUrl, latitude, longitude, apiKey, jwt);
			return parseImdPayload(payload, state, district, latitude, longitude);
		} catch (ExternalApiException ex) {
			if (ex.getCategory() == ErrorCategory.UNAUTHORIZED) {
				// Cached JWT may have expired early on provider side; refresh once safely.
				String refreshedJwt = getOrRefreshToken(true);
				JsonNode payload = callForecast(forecastUrl, latitude, longitude, apiKey, refreshedJwt);
				return parseImdPayload(payload, state, district, latitude, longitude);
			}
			throw ex;
		}
	}

	private JsonNode callForecast(
			String forecastUrl, BigDecimal latitude, BigDecimal longitude, String apiKey, String jwt) {
		return httpHelper.executeRequest(PROVIDER_CODE, "GET", forecastUrl, () ->
				httpHelper.client().get()
						.uri(forecastUrl + "?lat=" + latitude + "&lon=" + longitude)
						.header("X-API-KEY", apiKey)
						.header("Authorization", "Bearer " + jwt)
						.retrieve()
						.body(JsonNode.class)
		);
	}

	private String getOrRefreshToken(boolean forceRefresh) {
		CachedToken current = cachedToken.get();
		if (!forceRefresh && current != null && current.isValid()) {
			return current.token();
		}
		authLock.lock();
		try {
			current = cachedToken.get();
			if (!forceRefresh && current != null && current.isValid()) {
				return current.token();
			}
			var cfg = appProperties.getIntegrations();
			String baseUrl = ExternalCredentialSanitizer.sanitizeValue(cfg.getImdBaseUrl());
			String email = ExternalCredentialSanitizer.sanitizeValue(cfg.getImdEmail());
			String password = ExternalCredentialSanitizer.sanitizeValue(cfg.getImdPassword());
			String apiKey = ExternalCredentialSanitizer.sanitizeValue(cfg.getImdApiKey());

			CachedToken fresh = authenticate(baseUrl, email, password, apiKey, cfg.getImdTokenTtlMinutes());
			cachedToken.set(fresh);
			return fresh.token();
		} finally {
			authLock.unlock();
		}
	}

	void clearCachedToken() {
		cachedToken.set(null);
	}

	private CachedToken authenticate(
			String baseUrl, String email, String password, String apiKey, int defaultTtlMinutes) {
		String authUrl = baseUrl + "/api/oauth/token.php";
		JsonNode authNode = httpHelper.executeRequest(PROVIDER_CODE, "POST", authUrl, () ->
				httpHelper.client().post()
						.uri(authUrl)
						.contentType(MediaType.APPLICATION_JSON)
						.header("X-API-KEY", apiKey)
						.body(Map.of("email", email, "password", password))
						.retrieve()
						.body(JsonNode.class)
		);
		if (authNode == null || !authNode.hasNonNull("token") || !StringUtils.hasText(authNode.get("token").asString())) {
			throw new ExternalApiException(
					PROVIDER_CODE, "POST", authUrl, 401, ErrorCategory.UNAUTHORIZED, "",
					"IMD authentication response did not contain a bearer token.", null);
		}
		String token = authNode.get("token").asString().trim();
		Instant expiresAt = extractExpiry(token, authNode, defaultTtlMinutes);
		return new CachedToken(token, expiresAt);
	}

	private Instant extractExpiry(String token, JsonNode authNode, int defaultTtlMinutes) {
		if (authNode.hasNonNull("expires_in")) {
			long sec = authNode.get("expires_in").asLong(0L);
			if (sec > EXPIRY_SKEW_SECONDS) {
				return Instant.now().plusSeconds(sec - EXPIRY_SKEW_SECONDS);
			}
		}
		String[] parts = token.split("\\.");
		if (parts.length == 3) {
			try {
				byte[] decoded = Base64.getUrlDecoder().decode(parts[1]);
				JsonNode claims = objectMapper.readTree(new String(decoded, StandardCharsets.UTF_8));
				if (claims.hasNonNull("exp")) {
					long expEpoch = claims.get("exp").asLong(0L);
					if (expEpoch > 0) {
						return Instant.ofEpochSecond(expEpoch).minusSeconds(EXPIRY_SKEW_SECONDS);
					}
				}
			} catch (Exception ignored) {
				// Fall back to configured default TTL if token is opaque or non-standard JWT
			}
		}
		return Instant.now().plus(Math.max(5, defaultTtlMinutes), ChronoUnit.MINUTES);
	}

	List<ExternalWeatherDto> parseImdPayload(
			JsonNode payload, String state, String district, BigDecimal latitude, BigDecimal longitude) {
		if (payload == null) {
			return List.of();
		}
		List<ExternalWeatherDto> results = new ArrayList<>();
		String locationKey = buildLocationKey(state, district);
		Instant now = Instant.now();
		LocalDate today = DateTimeUtils.todayIst();

		JsonNode items = payload.isArray() ? payload : payload.path("data");
		if (items.isArray()) {
			int dayIndex = 0;
			for (JsonNode node : items) {
				LocalDate forecastDate = parseDate(node.path("date").asString(null), today.plusDays(dayIndex));
				BigDecimal minTemp = parseDecimal(node.path("min_temp"));
				BigDecimal maxTemp = parseDecimal(node.path("max_temp"));
				BigDecimal temp = parseDecimal(node.path("temp"));
				if (temp == null && minTemp != null && maxTemp != null) {
					temp = minTemp.add(maxTemp).divide(BigDecimal.valueOf(2));
				}
				Integer humidity = node.hasNonNull("humidity") ? node.get("humidity").asInt() : null;
				BigDecimal rainfall = parseDecimal(node.path("rainfall"));
				String condition = node.path("weather").asString("Reported by IMD");
				String warning = node.path("warning").asString(null);
				boolean isAlert = StringUtils.hasText(warning) && !"NIL".equalsIgnoreCase(warning.trim());

				results.add(new ExternalWeatherDto(
						locationKey, state, district, latitude, longitude,
						dayIndex == 0 ? "OBSERVATION" : "FORECAST",
						now, forecastDate, temp, minTemp, maxTemp, humidity,
						rainfall != null ? rainfall : BigDecimal.ZERO,
						parseDecimal(node.path("wind_speed")),
						node.path("wind_direction").asString(null),
						condition, warning, isAlert, isAlert ? "WARNING" : null,
						PROVIDER_CODE, node.path("station_id").asString(locationKey)
				));
				dayIndex++;
			}
		}
		return results;
	}

	private LocalDate parseDate(String raw, LocalDate fallback) {
		if (!StringUtils.hasText(raw)) {
			return fallback;
		}
		try {
			return LocalDate.parse(raw.trim());
		} catch (Exception ex) {
			return fallback;
		}
	}

	private BigDecimal parseDecimal(JsonNode node) {
		if (node == null || node.isMissingNode() || node.isNull()) {
			return null;
		}
		String text = node.asString("").trim();
		if (text.isEmpty() || "NA".equalsIgnoreCase(text)) {
			return null;
		}
		try {
			return new BigDecimal(text);
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	private String buildLocationKey(String state, String district) {
		return (state + "_" + district).trim().toLowerCase().replaceAll("\\s+", "_");
	}

	private record CachedToken(String token, Instant expiresAt) {
		boolean isValid() {
			return StringUtils.hasText(token) && expiresAt != null && Instant.now().isBefore(expiresAt);
		}
	}
}
