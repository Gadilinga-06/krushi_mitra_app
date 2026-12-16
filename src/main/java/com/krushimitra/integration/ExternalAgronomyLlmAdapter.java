package com.krushimitra.integration;

import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.krushimitra.config.AppProperties;
import com.krushimitra.constants.AssistantLanguage;

import tools.jackson.databind.JsonNode;

/**
 * Optional external agronomy guidance adapter (e.g., Gemini API).
 * Disabled by default unless ASSISTANT_LLM_ENABLED=true and ASSISTANT_LLM_KEY are set.
 * Privacy guard: receives ONLY anonymized general agronomy question text and language,
 * never personal farmer names, locations, financials, or private records.
 */
@Component
public class ExternalAgronomyLlmAdapter {

	private static final Logger log = LoggerFactory.getLogger(ExternalAgronomyLlmAdapter.class);

	public static final String PROVIDER_CODE = "GEMINI_LLM";

	private final AppProperties appProperties;
	private final ResilientHttpClientHelper httpHelper;

	public ExternalAgronomyLlmAdapter(AppProperties appProperties, ResilientHttpClientHelper httpHelper) {
		this.appProperties = appProperties;
		this.httpHelper = httpHelper;
	}

	public boolean isEnabled() {
		var cfg = appProperties.getIntegrations();
		return cfg.isAssistantLlmEnabled()
				&& ExternalCredentialSanitizer.sanitizeValue(cfg.getAssistantLlmUrl()) != null
				&& ExternalCredentialSanitizer.isUsableCredential(cfg.getAssistantLlmKey());
	}

	public String askGeneralAgronomyQuestion(String sanitizedQuestion, AssistantLanguage language) {
		if (!isEnabled() || !StringUtils.hasText(sanitizedQuestion)) {
			return null;
		}
		String endpoint = ExternalCredentialSanitizer.sanitizeValue(appProperties.getIntegrations().getAssistantLlmUrl());
		String apiKey = ExternalCredentialSanitizer.sanitizeValue(appProperties.getIntegrations().getAssistantLlmKey());
		String prompt = "You are an agricultural extension assistant referencing ICAR, KVK, and State Agriculture Departments. "
				+ "Answer clearly in simple " + language.getDisplayName() + ". "
				+ "Never invent chemical pesticide dosages, never fabricate market prices or weather data, "
				+ "and advise consulting a local KVK or Agricultural Advisor if unsure. "
				+ "Question: " + sanitizedQuestion.trim();

		Map<String, Object> payload = Map.of(
				"contents", List.of(Map.of(
						"parts", List.of(Map.of("text", prompt))
				))
		);

		try {
			JsonNode response = httpHelper.executeRequest(PROVIDER_CODE, "POST", endpoint, () ->
					httpHelper.client().post()
							.uri(endpoint)
							.contentType(MediaType.APPLICATION_JSON)
							.header("x-goog-api-key", apiKey)
							.body(payload)
							.retrieve()
							.body(JsonNode.class)
			);
			return parseGeminiReply(response);
		} catch (Exception ex) {
			log.warn("External agronomy LLM unavailable, falling back to local verified reference: {}",
					ExternalCredentialSanitizer.redactSecrets(ex.getMessage()));
			return null;
		}
	}

	String parseGeminiReply(JsonNode root) {
		if (root == null) {
			return null;
		}
		JsonNode candidates = root.path("candidates");
		if (!candidates.isArray() || candidates.isEmpty()) {
			return null;
		}
		JsonNode parts = candidates.get(0).path("content").path("parts");
		if (!parts.isArray() || parts.isEmpty()) {
			return null;
		}
		String text = parts.get(0).path("text").asString("").trim();
		return text.isEmpty() ? null : text;
	}
}
