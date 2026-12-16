package com.krushimitra.integration;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.krushimitra.config.AppProperties;
import com.krushimitra.dto.ExternalMarketPriceDto;
import com.krushimitra.utils.DateTimeUtils;

import tools.jackson.databind.JsonNode;

/**
 * Official OGD Platform India (data.gov.in) adapter for AGMARKNET daily mandi prices
 * (Resource ID: 9ef84268-d588-465a-a308-a864a43d0070), published under GODL-India.
 */
@Component
public class DataGovMarketAdapter implements MarketPriceProviderAdapter {

	private static final Logger log = LoggerFactory.getLogger(DataGovMarketAdapter.class);
	public static final String PROVIDER_CODE = "AGMARKNET / data.gov.in (GODL)";
	private static final DateTimeFormatter DD_MM_YYYY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private final AppProperties appProperties;
	private final ResilientHttpClientHelper httpHelper;

	public DataGovMarketAdapter(AppProperties appProperties, ResilientHttpClientHelper httpHelper) {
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
		return cfg.isMarketSyncEnabled()
				&& ExternalCredentialSanitizer.sanitizeValue(cfg.getMarketApiUrl()) != null
				&& ExternalCredentialSanitizer.isUsableCredential(cfg.getMarketApiKey());
	}

	@Override
	public List<ExternalMarketPriceDto> fetchPrices(String state, String commodity, int offset, int limit) {
		if (!isEnabled()) {
			return List.of();
		}
		var cfg = appProperties.getIntegrations();
		String baseUrl = ExternalCredentialSanitizer.sanitizeValue(cfg.getMarketApiUrl());
		String apiKey = ExternalCredentialSanitizer.sanitizeValue(cfg.getMarketApiKey());
		StringBuilder url = new StringBuilder(baseUrl)
				.append("?api-key=").append(encode(apiKey))
				.append("&format=json")
				.append("&offset=").append(Math.max(0, offset))
				.append("&limit=").append(Math.min(Math.max(1, limit), 1000));

		if (StringUtils.hasText(state)) {
			url.append("&filters[state]=").append(encode(state.trim()));
		}
		if (StringUtils.hasText(commodity)) {
			url.append("&filters[commodity]=").append(encode(commodity.trim()));
		}

		JsonNode payload = httpHelper.executeRequest(PROVIDER_CODE, "GET", baseUrl, () ->
				httpHelper.client().get()
						.uri(URI.create(url.toString()))
						.retrieve()
						.body(JsonNode.class)
		);
		return parsePayload(payload);
	}

	List<ExternalMarketPriceDto> parsePayload(JsonNode payload) {
		if (payload == null) {
			return List.of();
		}
		JsonNode records = payload.path("records");
		if (!records.isArray()) {
			log.warn("Unexpected data.gov.in response: 'records' array missing");
			return List.of();
		}
		List<ExternalMarketPriceDto> results = new ArrayList<>();
		Instant now = Instant.now();

		for (JsonNode row : records) {
			try {
				String state = textOrNull(row, "state");
				String district = textOrNull(row, "district");
				String market = textOrNull(row, "market");
				String commodity = textOrNull(row, "commodity");
				BigDecimal minPrice = parsePositiveOrZero(row.path("min_price"));
				BigDecimal maxPrice = parsePositiveOrZero(row.path("max_price"));
				BigDecimal modalPrice = parsePositiveOrZero(row.path("modal_price"));
				LocalDate priceDate = parseArrivalDate(textOrNull(row, "arrival_date"));

				if (!StringUtils.hasText(state) || !StringUtils.hasText(district)
						|| !StringUtils.hasText(market) || !StringUtils.hasText(commodity)
						|| modalPrice == null || priceDate == null) {
					continue;
				}
				if (minPrice == null) minPrice = modalPrice;
				if (maxPrice == null) maxPrice = modalPrice;

				results.add(new ExternalMarketPriceDto(
						state,
						district,
						market,
						commodity,
						textOrNull(row, "variety"),
						textOrNull(row, "grade"),
						priceDate,
						minPrice,
						maxPrice,
						modalPrice,
						parsePositiveOrZero(row.path("arrival_quantity")),
						"Quintal",
						PROVIDER_CODE,
						now
				));
			} catch (Exception ex) {
				log.debug("Skipped malformed market price record: {}", ex.getMessage());
			}
		}
		return results;
	}

	private LocalDate parseArrivalDate(String raw) {
		if (!StringUtils.hasText(raw)) {
			return DateTimeUtils.todayIst();
		}
		String trimmed = raw.trim();
		try {
			return LocalDate.parse(trimmed, DD_MM_YYYY);
		} catch (DateTimeParseException ignored) {
			try {
				return LocalDate.parse(trimmed);
			} catch (DateTimeParseException ex) {
				return null;
			}
		}
	}

	private String textOrNull(JsonNode row, String field) {
		JsonNode node = row.path(field);
		if (node.isMissingNode() || node.isNull()) {
			return null;
		}
		String val = node.asString("").trim();
		return val.isEmpty() ? null : val;
	}

	private BigDecimal parsePositiveOrZero(JsonNode node) {
		if (node == null || node.isMissingNode() || node.isNull()) {
			return null;
		}
		String val = node.asString("").trim();
		if (val.isEmpty() || "NA".equalsIgnoreCase(val)) {
			return null;
		}
		try {
			BigDecimal num = new BigDecimal(val);
			return num.compareTo(BigDecimal.ZERO) >= 0 ? num : null;
		} catch (NumberFormatException ex) {
			return null;
		}
	}

	private String encode(String value) {
		return URLEncoder.encode(value, StandardCharsets.UTF_8);
	}
}
