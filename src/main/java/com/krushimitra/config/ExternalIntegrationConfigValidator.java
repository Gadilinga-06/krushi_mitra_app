package com.krushimitra.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.krushimitra.integration.ExternalCredentialSanitizer;

/**
 * Validates external integration properties after startup and logs sanitized readiness diagnostics
 * without ever exposing API keys, tokens, or passwords.
 */
@Component
public class ExternalIntegrationConfigValidator implements SmartInitializingSingleton {

	private static final Logger log = LoggerFactory.getLogger(ExternalIntegrationConfigValidator.class);

	private final AppProperties appProperties;

	public ExternalIntegrationConfigValidator(AppProperties appProperties) {
		this.appProperties = appProperties;
	}

	@Override
	public void afterSingletonsInstantiated() {
		var cfg = appProperties.getIntegrations();

		logProviderState("Open-Meteo Weather",
				cfg.isOpenMeteoEnabled(),
				ExternalCredentialSanitizer.isUsableCredential(cfg.getWeatherApiKey()),
				"none (free) or ?apikey= (commercial)");

		if (cfg.isImdEnabled()) {
			boolean ok = ExternalCredentialSanitizer.isUsableCredential(cfg.getImdApiKey())
					&& ExternalCredentialSanitizer.isUsableCredential(cfg.getImdEmail())
					&& ExternalCredentialSanitizer.isUsableCredential(cfg.getImdPassword());
			logProviderState("IMD Weather", true, ok, "POST /api/oauth/token.php -> X-API-KEY + Bearer JWT");
			if (!ok) {
				log.warn("IMD Weather is enabled (WEATHER_IMD_ENABLED=true) but WEATHER_IMD_EMAIL, WEATHER_IMD_PASSWORD, or WEATHER_IMD_API_KEY is missing/placeholder.");
			}
		}

		if (cfg.isMarketSyncEnabled()) {
			boolean ok = ExternalCredentialSanitizer.isUsableCredential(cfg.getMarketApiKey());
			logProviderState("data.gov.in APMC Market", true, ok, "?api-key= (DATA_GOV_API_KEY)");
			if (!ok) {
				log.warn("Market Sync is enabled (MARKET_SYNC_ENABLED=true) but DATA_GOV_API_KEY is missing or contains a placeholder value.");
			}
		}

		if (cfg.isDiseasePlantidEnabled()) {
			boolean ok = cfg.resolvePlantIdApiKey() != null;
			logProviderState("Kindwise Plant.id", true, ok, "Header Api-Key (DISEASE_PLANTID_KEY)");
			if (!ok) {
				log.warn("Plant.id is enabled (DISEASE_PLANTID_ENABLED=true) but DISEASE_PLANTID_KEY is missing/placeholder or conflicts with an hf_ token.");
			}
		}

		if (cfg.isDiseaseHfEnabled()) {
			boolean ok = cfg.resolveHuggingFaceApiKey() != null;
			logProviderState("HuggingFace Crop ViT", true, ok, "Header Authorization: Bearer (DISEASE_HF_KEY)");
			if (!ok) {
				log.warn("Hugging Face ViT is enabled (DISEASE_HF_ENABLED=true) but DISEASE_HF_KEY is missing/placeholder.");
			}
		}

		if (cfg.isMyschemeApiEnabled()) {
			boolean hasKey = ExternalCredentialSanitizer.isUsableCredential(cfg.getMyschemeApiKey());
			boolean hasClientId = ExternalCredentialSanitizer.isUsableCredential(cfg.getMyschemeClientId());
			logProviderState("myScheme API Setu", true, hasKey, "Header X-APISETU-APIKEY" + (hasClientId ? " + X-APISETU-CLIENTID" : ""));
			if (!hasKey) {
				log.warn("myScheme API is enabled (MYSCHEME_API_ENABLED=true) but MYSCHEME_API_KEY is missing/placeholder.");
			} else if (!hasClientId) {
				log.info("myScheme API Setu is enabled without MYSCHEME_CLIENT_ID; set MYSCHEME_CLIENT_ID if required by your API Setu subscription.");
			}
		}

		if (cfg.isAssistantLlmEnabled()) {
			boolean ok = ExternalCredentialSanitizer.isUsableCredential(cfg.getAssistantLlmKey());
			logProviderState("Gemini Agronomy LLM", true, ok, "Header x-goog-api-key (ASSISTANT_LLM_KEY)");
			if (!ok) {
				log.warn("Assistant LLM is enabled (ASSISTANT_LLM_ENABLED=true) but ASSISTANT_LLM_KEY is missing/placeholder.");
			}
		}

		if (StringUtils.hasText(cfg.getSmsApiUrl())) {
			boolean ok = ExternalCredentialSanitizer.isUsableCredential(cfg.getSmsApiKey());
			String authScheme = StringUtils.hasText(cfg.getSmsAuthPrefix())
					? cfg.getSmsAuthHeader() + ": " + cfg.getSmsAuthPrefix().trim() + " <key>"
					: cfg.getSmsAuthHeader() + ": <key>";
			logProviderState("SMS Gateway", ok, ok, authScheme);
			if (!ok) {
				log.warn("SMS_API_URL is configured but SMS_API_KEY is missing or contains a placeholder value.");
			}
		}
	}

	private void logProviderState(String name, boolean enabled, boolean credentialPresent, String authFormat) {
		log.info("Integration [{}] -> enabled={}, credentialsConfigured={}, auth={}",
				name, enabled, credentialPresent, authFormat);
	}
}
