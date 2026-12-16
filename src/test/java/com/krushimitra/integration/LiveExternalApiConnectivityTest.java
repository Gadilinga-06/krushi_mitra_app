package com.krushimitra.integration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.math.BigDecimal;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import com.krushimitra.config.AppProperties;
import com.krushimitra.constants.AssistantLanguage;

/**
 * Opt-in real external API connectivity checks (excluded from default offline unit runs).
 * Run with: mvn test -Dgroups=live-api -DWEATHER_OPEN_METEO_ENABLED=true
 */
@Tag("live-api")
class LiveExternalApiConnectivityTest {

	@Test
	void verifyLiveUnauthenticatedOpenMeteo() {
		AppProperties props = new AppProperties();
		props.getIntegrations().setOpenMeteoEnabled(true);
		props.getIntegrations().setWeatherApiUrl("https://api.open-meteo.com/v1/forecast");

		OpenMeteoWeatherAdapter adapter = new OpenMeteoWeatherAdapter(
				props, new ResilientHttpClientHelper(RestClient.builder(), props));

		var result = adapter.fetchWeather("Karnataka", "Mandya", new BigDecimal("12.5218"), new BigDecimal("76.8951"));
		assertFalse(result.isEmpty(), "Expected live Open-Meteo observation & forecast records");
		assertNotNull(result.get(0).temperatureCelsius());
	}

	@Test
	void verifyLiveDataGovMarketIfKeyProvided() {
		String key = System.getenv("DATA_GOV_API_KEY");
		Assumptions.assumeTrue(ExternalCredentialSanitizer.isUsableCredential(key), "DATA_GOV_API_KEY not configured");

		AppProperties props = new AppProperties();
		props.getIntegrations().setMarketSyncEnabled(true);
		props.getIntegrations().setMarketApiUrl("https://api.data.gov.in/resource/9ef84268-d588-465a-a308-a864a43d0070");
		props.getIntegrations().setMarketApiKey(key);

		DataGovMarketAdapter adapter = new DataGovMarketAdapter(
				props, new ResilientHttpClientHelper(RestClient.builder(), props));
		var prices = adapter.fetchPrices("Karnataka", null, 0, 5);
		assertNotNull(prices);
	}

	@Test
	void verifyLiveGeminiLlmIfKeyProvided() {
		String key = System.getenv("ASSISTANT_LLM_KEY");
		Assumptions.assumeTrue(ExternalCredentialSanitizer.isUsableCredential(key), "ASSISTANT_LLM_KEY not configured");

		AppProperties props = new AppProperties();
		props.getIntegrations().setAssistantLlmEnabled(true);
		props.getIntegrations().setAssistantLlmUrl("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent");
		props.getIntegrations().setAssistantLlmKey(key);

		ExternalAgronomyLlmAdapter adapter = new ExternalAgronomyLlmAdapter(
				props, new ResilientHttpClientHelper(RestClient.builder(), props));
		String reply = adapter.askGeneralAgronomyQuestion("What soil suits Ragi?", AssistantLanguage.ENGLISH);
		assertNotNull(reply);
	}
}
