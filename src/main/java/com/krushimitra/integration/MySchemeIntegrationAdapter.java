package com.krushimitra.integration;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.krushimitra.config.AppProperties;

import tools.jackson.databind.JsonNode;

/**
 * Authorized API Setu / myScheme integration adapter.
 * Disabled by default unless MYSCHEME_API_ENABLED=true and MYSCHEME_API_KEY are configured.
 * Does not scrape HTML portals or bypass government authentication.
 */
@Component
public class MySchemeIntegrationAdapter {

	private static final Logger log = LoggerFactory.getLogger(MySchemeIntegrationAdapter.class);

	public static final String PROVIDER_CODE = "MYSCHEME_API_SETU";

	private final AppProperties appProperties;
	private final ResilientHttpClientHelper httpHelper;

	public MySchemeIntegrationAdapter(AppProperties appProperties, ResilientHttpClientHelper httpHelper) {
		this.appProperties = appProperties;
		this.httpHelper = httpHelper;
	}

	public boolean isEnabled() {
		var cfg = appProperties.getIntegrations();
		return cfg.isMyschemeApiEnabled()
				&& ExternalCredentialSanitizer.sanitizeValue(cfg.getMyschemeApiUrl()) != null
				&& ExternalCredentialSanitizer.isUsableCredential(cfg.getMyschemeApiKey());
	}

	public List<ExternalSchemeSummary> fetchAuthorizedAgricultureSchemes(String stateFilter) {
		if (!isEnabled()) {
			return List.of();
		}
		var cfg = appProperties.getIntegrations();
		String baseUrl = ExternalCredentialSanitizer.sanitizeValue(cfg.getMyschemeApiUrl());
		String apiKey = ExternalCredentialSanitizer.sanitizeValue(cfg.getMyschemeApiKey());
		String clientId = ExternalCredentialSanitizer.isUsableCredential(cfg.getMyschemeClientId())
				? ExternalCredentialSanitizer.sanitizeValue(cfg.getMyschemeClientId()) : null;
		String fullUrl = baseUrl + "?category=Agriculture"
				+ (StringUtils.hasText(stateFilter)
						? "&state=" + java.net.URLEncoder.encode(stateFilter.trim(), java.nio.charset.StandardCharsets.UTF_8)
						: "");

		try {
			JsonNode response = httpHelper.executeRequest(PROVIDER_CODE, "GET", baseUrl, () -> {
				var spec = httpHelper.client().get()
						.uri(java.net.URI.create(fullUrl))
						.header("X-APISETU-APIKEY", apiKey);
				if (clientId != null) {
					spec = spec.header("X-APISETU-CLIENTID", clientId);
				}
				return spec.retrieve().body(JsonNode.class);
			});
			return parseSchemesResponse(response);
		} catch (Exception ex) {
			log.warn("Authorized myScheme API call skipped/failed: {}", ExternalCredentialSanitizer.redactSecrets(ex.getMessage()));
			return List.of();
		}
	}

	List<ExternalSchemeSummary> parseSchemesResponse(JsonNode root) {
		if (root == null) {
			return List.of();
		}
		JsonNode items = root.path("schemes");
		if (!items.isArray()) {
			items = root.path("data");
		}
		if (!items.isArray()) {
			return List.of();
		}
		List<ExternalSchemeSummary> results = new ArrayList<>();
		for (JsonNode node : items) {
			String code = node.path("schemeCode").asString(node.path("slug").asString("")).trim();
			String title = node.path("schemeName").asString(node.path("title").asString("")).trim();
			if (title.isEmpty()) {
				continue;
			}
			results.add(new ExternalSchemeSummary(
					code,
					title,
					node.path("ministry").asString(node.path("department").asString("")).trim(),
					node.path("state").asString("").trim(),
					node.path("url").asString("https://www.myscheme.gov.in/").trim()
			));
		}
		return results;
	}

	public record ExternalSchemeSummary(
			String schemeCode,
			String title,
			String department,
			String stateName,
			String officialUrl
	) {
	}
}
