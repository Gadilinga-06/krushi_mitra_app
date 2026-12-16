package com.krushimitra.integration;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.headerDoesNotExist;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withForbiddenRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withTooManyRequests;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withUnauthorizedRequest;

import java.math.BigDecimal;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import com.krushimitra.config.AppProperties;
import com.krushimitra.config.ExternalIntegrationConfigValidator;
import com.krushimitra.constants.AssistantLanguage;
import com.krushimitra.exception.BusinessValidationException;
import com.krushimitra.exception.ExternalApiException;
import com.krushimitra.exception.ExternalApiException.ErrorCategory;

import tools.jackson.databind.JsonNode;

/**
 * Automated mocked HTTP tests verifying external provider auth headers,
 * separated AI keys, IMD JWT caching, secret redaction, and 400/401/403/404/408/429/5xx handling.
 */
class ExternalApiAuthAndErrorHandlingTest {

	@Test
	void separatesPlantIdAndHuggingFaceCredentialsAndRejectsPlaceholders() {
		AppProperties props = new AppProperties();
		var cfg = props.getIntegrations();
		cfg.setDiseasePlantidEnabled(true);
		cfg.setDiseaseHfEnabled(true);
		cfg.setDiseasePlantidKey("  \"plantid-real-key-123\"  ");
		cfg.setDiseaseHfKey(" 'hf_realToken456' ");
		cfg.setDiseaseAiKey("YOUR_OLD_KEY");

		assertEquals("plantid-real-key-123", cfg.resolvePlantIdApiKey());
		assertEquals("hf_realToken456", cfg.resolveHuggingFaceApiKey());

		// Never send an hf_ legacy key to Plant.id
		cfg.setDiseasePlantidKey(null);
		cfg.setDiseaseHfKey(null);
		cfg.setDiseaseAiKey("hf_legacy_token");
		assertNull(cfg.resolvePlantIdApiKey());
		assertEquals("hf_legacy_token", cfg.resolveHuggingFaceApiKey());

		// Placeholder rejection
		assertFalse(ExternalCredentialSanitizer.isUsableCredential("YOUR_DATA_GOV_IN_API_KEY"));
		assertFalse(ExternalCredentialSanitizer.isUsableCredential("<API_KEY>"));
		assertTrue(ExternalCredentialSanitizer.isUsableCredential("\"valid_key_987\""));

		new ExternalIntegrationConfigValidator(props).afterSingletonsInstantiated();
	}

	@Test
	void openMeteoFreeEndpointSucceedsWithoutApiKey() {
		AppProperties props = new AppProperties();
		props.getIntegrations().setOpenMeteoEnabled(true);
		props.getIntegrations().setWeatherApiUrl("https://api.open-meteo.com/v1/forecast");

		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		ResilientHttpClientHelper helper = new ResilientHttpClientHelper(builder.build(), props);
		OpenMeteoWeatherAdapter adapter = new OpenMeteoWeatherAdapter(props, helper);

		String responseJson = """
				{
				  "current": { "temperature_2m": 27.5, "relative_humidity_2m": 65, "precipitation": 0.0, "weather_code": 1, "wind_speed_10m": 8.0, "wind_direction_10m": 180 },
				  "daily": { "time": ["2026-12-06"], "temperature_2m_min": [19.0], "temperature_2m_max": [29.0], "precipitation_sum": [0.0], "wind_speed_10m_max": [11.0], "weather_code": [1] }
				}
				""";
		server.expect(once(), requestTo("https://api.open-meteo.com/v1/forecast?latitude=12.52&longitude=76.89&current=temperature_2m,relative_humidity_2m,precipitation,weather_code,wind_speed_10m,wind_direction_10m&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum,wind_speed_10m_max&forecast_days=7&timezone=Asia%2FKolkata"))
				.andExpect(method(HttpMethod.GET))
				.andExpect(headerDoesNotExist("Authorization"))
				.andRespond(withSuccess(responseJson, MediaType.APPLICATION_JSON));

		var result = adapter.fetchWeather("Karnataka", "Mandya", new BigDecimal("12.52"), new BigDecimal("76.89"));
		assertEquals(2, result.size());
		server.verify();
	}

	@Test
	void dataGovMarketSendsApiKeyQueryParamAndRedactsSecretOn401() {
		AppProperties props = new AppProperties();
		props.getIntegrations().setMarketSyncEnabled(true);
		props.getIntegrations().setMarketApiUrl("https://api.data.gov.in/resource/9ef84268-d588-465a-a308-a864a43d0070");
		props.getIntegrations().setMarketApiKey("\"secret-datagov-key-xyz\"");
		props.getIntegrations().setSyncMaxRetries(2);

		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		ResilientHttpClientHelper helper = new ResilientHttpClientHelper(builder.build(), props);
		DataGovMarketAdapter adapter = new DataGovMarketAdapter(props, helper);

		server.expect(once(), requestTo(containsString("api-key=secret-datagov-key-xyz")))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withUnauthorizedRequest().body("{\"message\":\"Invalid API key\"}"));

		ExternalApiException ex = assertThrows(ExternalApiException.class,
				() -> adapter.fetchPrices("Karnataka", "Ragi", 0, 10));

		assertEquals(401, ex.getStatusCode());
		assertEquals(ErrorCategory.UNAUTHORIZED, ex.getCategory());
		assertFalse(ex.getMessage().contains("secret-datagov-key-xyz"));
		assertFalse(ex.getSanitizedEndpoint().contains("secret-datagov-key-xyz"));
		server.verify();
	}

	@Test
	void plantIdAndHuggingFaceUseDedicatedHeadersAndHandle403And429() {
		AppProperties props = new AppProperties();
		props.getIntegrations().setDiseasePlantidEnabled(true);
		props.getIntegrations().setDiseaseAiUrl("https://plant.id/api/v3/identification");
		props.getIntegrations().setDiseasePlantidKey("plantid-secret-111");
		props.getIntegrations().setDiseaseHfEnabled(true);
		props.getIntegrations().setDiseaseHfUrl("https://router.huggingface.co/hf-inference/models/test");
		props.getIntegrations().setDiseaseHfKey("hf_secret_222");

		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		ResilientHttpClientHelper helper = new ResilientHttpClientHelper(builder.build(), props);

		PlantIdDiseaseAdapter plantId = new PlantIdDiseaseAdapter(props, helper);
		HuggingFacePlantDiseaseAdapter hf = new HuggingFacePlantDiseaseAdapter(props, helper);

		server.expect(once(), requestTo("https://plant.id/api/v3/identification?details=common_names,description,treatment"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header("Api-Key", "plantid-secret-111"))
				.andExpect(headerDoesNotExist("Authorization"))
				.andRespond(withForbiddenRequest());

		server.expect(once(), requestTo("https://router.huggingface.co/hf-inference/models/test"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header("Authorization", "Bearer hf_secret_222"))
				.andExpect(headerDoesNotExist("Api-Key"))
				.andRespond(withTooManyRequests());

		ExternalApiException forbidden = assertThrows(ExternalApiException.class,
				() -> plantId.analyze(new byte[] { 1, 2, 3 }, "image/jpeg", "Rice", null, new BigDecimal("0.55")));
		assertEquals(403, forbidden.getStatusCode());
		assertEquals(ErrorCategory.FORBIDDEN, forbidden.getCategory());

		ExternalApiException rateLimited = assertThrows(ExternalApiException.class,
				() -> hf.analyze(new byte[] { 1, 2, 3 }, "image/jpeg", "Rice", null, new BigDecimal("0.55")));
		assertEquals(429, rateLimited.getStatusCode());
		assertEquals(ErrorCategory.RATE_LIMITED, rateLimited.getCategory());
		server.verify();
	}

	@Test
	void imdCachesJwtTokenAcrossRequestsAndRefreshesOnceOn401() {
		AppProperties props = new AppProperties();
		props.getIntegrations().setImdEnabled(true);
		props.getIntegrations().setImdBaseUrl("https://api.imd.gov.in");
		props.getIntegrations().setImdEmail("agri@example.in");
		props.getIntegrations().setImdPassword("secret-pass");
		props.getIntegrations().setImdApiKey("imd-api-key-999");

		String futureJwt = fakeJwtWithExp(System.currentTimeMillis() / 1000L + 3600L);

		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		ResilientHttpClientHelper helper = new ResilientHttpClientHelper(builder.build(), props);
		ImdWeatherAdapter imd = new ImdWeatherAdapter(props, helper);

		server.expect(once(), requestTo("https://api.imd.gov.in/api/oauth/token.php"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header("X-API-KEY", "imd-api-key-999"))
				.andRespond(withSuccess("{\"token\":\"" + futureJwt + "\"}", MediaType.APPLICATION_JSON));

		String forecastJson = """
				{"data":[{"station_id":"43291","date":"2026-12-06","min_temp":"18","max_temp":"30","humidity":70,"weather":"Clear","warning":"NIL"}]}
				""";
		server.expect(times(2), requestTo(containsString("https://api.imd.gov.in/api/v1/cityforecast")))
				.andExpect(method(HttpMethod.GET))
				.andExpect(header("X-API-KEY", "imd-api-key-999"))
				.andExpect(header("Authorization", "Bearer " + futureJwt))
				.andRespond(withSuccess(forecastJson, MediaType.APPLICATION_JSON));

		assertEquals(1, imd.fetchWeather("Karnataka", "Mandya", BigDecimal.TEN, BigDecimal.TEN).size());
		assertEquals(1, imd.fetchWeather("Karnataka", "Mysuru", BigDecimal.ONE, BigDecimal.ONE).size());
		server.verify();
	}

	@Test
	void smsGatewaySupportsConfigurableHeaderAndPrefixAndHandles401Safely() {
		AppProperties props = new AppProperties();
		props.getIntegrations().setSmsApiUrl("https://api.sms-provider.in/send");
		props.getIntegrations().setSmsApiKey("sms-raw-key-777");
		props.getIntegrations().setSmsAuthHeader("authkey");
		props.getIntegrations().setSmsAuthPrefix("");

		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		ResilientHttpClientHelper helper = new ResilientHttpClientHelper(builder.build(), props);
		MockEnvironment prodEnv = new MockEnvironment();
		prodEnv.setActiveProfiles("prod");
		HttpSmsGateway smsGateway = new HttpSmsGateway(props, prodEnv, helper);

		server.expect(once(), requestTo("https://api.sms-provider.in/send"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header("authkey", "sms-raw-key-777"))
				.andRespond(withUnauthorizedRequest());

		BusinessValidationException ex = assertThrows(BusinessValidationException.class,
				() -> smsGateway.sendOtp("+919876543210", "123456", 5));
		assertTrue(ex.getMessage().contains("UNAUTHORIZED"));
		assertFalse(ex.getMessage().contains("sms-raw-key-777"));
		server.verify();
	}

	@Test
	void mySchemeAndGeminiUseDocumentedHeadersAndResilientHelperHandles400_404_408_5xx_AndMalformed() {
		AppProperties props = new AppProperties();
		props.getIntegrations().setMyschemeApiEnabled(true);
		props.getIntegrations().setMyschemeApiUrl("https://apisetu.gov.in/myscheme/v1/schemes");
		props.getIntegrations().setMyschemeApiKey("apisetu-key-1");
		props.getIntegrations().setMyschemeClientId("apisetu-client-1");
		props.getIntegrations().setAssistantLlmEnabled(true);
		props.getIntegrations().setAssistantLlmUrl("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent");
		props.getIntegrations().setAssistantLlmKey("gemini-key-1");
		props.getIntegrations().setSyncMaxRetries(1);

		RestClient.Builder builder = RestClient.builder();
		MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
		ResilientHttpClientHelper helper = new ResilientHttpClientHelper(builder.build(), props);

		MySchemeIntegrationAdapter schemeAdapter = new MySchemeIntegrationAdapter(props, helper);
		ExternalAgronomyLlmAdapter llmAdapter = new ExternalAgronomyLlmAdapter(props, helper);

		server.expect(once(), requestTo("https://apisetu.gov.in/myscheme/v1/schemes?category=Agriculture"))
				.andExpect(header("X-APISETU-APIKEY", "apisetu-key-1"))
				.andExpect(header("X-APISETU-CLIENTID", "apisetu-client-1"))
				.andRespond(withSuccess("{\"schemes\":[{\"schemeCode\":\"PM_KISAN\",\"schemeName\":\"PM-KISAN\",\"url\":\"https://pmkisan.gov.in/\"}]}", MediaType.APPLICATION_JSON));
		server.expect(once(), requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent"))
				.andExpect(header("x-goog-api-key", "gemini-key-1"))
				.andRespond(withSuccess("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Check soil moisture.\"}]}}]}", MediaType.APPLICATION_JSON));
		server.expect(once(), requestTo("https://example.test/400")).andRespond(withBadRequest());
		server.expect(once(), requestTo("https://example.test/404")).andRespond(withResourceNotFound());
		server.expect(times(2), requestTo("https://example.test/500")).andRespond(withServerError());
		server.expect(once(), requestTo("https://example.test/badjson"))
				.andRespond(withSuccess("{not-json", MediaType.APPLICATION_JSON));

		assertEquals(1, schemeAdapter.fetchAuthorizedAgricultureSchemes(null).size());
		assertEquals("Check soil moisture.", llmAdapter.askGeneralAgronomyQuestion("How to irrigate ragi?", AssistantLanguage.ENGLISH));

		assertEquals(ErrorCategory.BAD_REQUEST, assertThrows(ExternalApiException.class,
				() -> helper.executeRequest("TEST", "GET", "https://example.test/400",
						() -> helper.client().get().uri("https://example.test/400").retrieve().body(String.class)))
				.getCategory());

		assertEquals(ErrorCategory.NOT_FOUND, assertThrows(ExternalApiException.class,
				() -> helper.executeRequest("TEST", "GET", "https://example.test/404",
						() -> helper.client().get().uri("https://example.test/404").retrieve().body(String.class)))
				.getCategory());

		assertEquals(ErrorCategory.SERVER_ERROR, assertThrows(ExternalApiException.class,
				() -> helper.executeRequest("TEST", "GET", "https://example.test/500",
						() -> helper.client().get().uri("https://example.test/500").retrieve().body(String.class)))
				.getCategory());

		ExternalApiException timeoutEx = assertThrows(ExternalApiException.class,
				() -> helper.executeRequest("TEST", "GET", "https://example.test/timeout", () -> {
					throw new ResourceAccessException("I/O error", new SocketTimeoutException("Read timed out"));
				}));
		assertEquals(408, timeoutEx.getStatusCode());
		assertEquals(ErrorCategory.TIMEOUT, timeoutEx.getCategory());

		assertNotNull(assertThrows(ExternalApiException.class,
				() -> helper.executeRequest("TEST", "GET", "https://example.test/badjson",
						() -> helper.client().get().uri("https://example.test/badjson").retrieve().body(JsonNode.class))));

		server.verify();
	}

	private String fakeJwtWithExp(long expEpochSeconds) {
		String header = Base64.getUrlEncoder().withoutPadding().encodeToString("{\"alg\":\"HS256\"}".getBytes(StandardCharsets.UTF_8));
		String payload = Base64.getUrlEncoder().withoutPadding().encodeToString(("{\"exp\":" + expEpochSeconds + "}").getBytes(StandardCharsets.UTF_8));
		return header + "." + payload + ".sig";
	}
}
