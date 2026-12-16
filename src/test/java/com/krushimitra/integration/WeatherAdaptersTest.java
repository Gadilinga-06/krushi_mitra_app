package com.krushimitra.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import com.krushimitra.config.AppProperties;
import com.krushimitra.dto.ExternalWeatherDto;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

class WeatherAdaptersTest {

	private final ObjectMapper mapper = new ObjectMapper();

	@Test
	void parsesOpenMeteoObservationAndSevenDayForecastWithAlerts() throws Exception {
		AppProperties props = new AppProperties();
		props.getIntegrations().setOpenMeteoEnabled(true);
		ResilientHttpClientHelper helper = new ResilientHttpClientHelper(RestClient.builder(), props);
		OpenMeteoWeatherAdapter adapter = new OpenMeteoWeatherAdapter(props, helper);

		String json = """
				{
				  "current": {
				    "temperature_2m": 29.4,
				    "relative_humidity_2m": 74,
				    "precipitation": 2.1,
				    "weather_code": 61,
				    "wind_speed_10m": 12.5,
				    "wind_direction_10m": 240
				  },
				  "daily": {
				    "time": ["2026-12-05", "2026-12-06"],
				    "temperature_2m_min": [19.5, 20.0],
				    "temperature_2m_max": [30.1, 28.0],
				    "precipitation_sum": [1.0, 42.5],
				    "wind_speed_10m_max": [14.0, 22.0],
				    "weather_code": [2, 95]
				  }
				}
				""";
		JsonNode root = mapper.readTree(json);
		List<ExternalWeatherDto> list = adapter.parseResponse(
				root, "Karnataka", "Mandya", new BigDecimal("12.52"), new BigDecimal("76.89"));

		assertEquals(3, list.size());
		assertEquals("OBSERVATION", list.get(0).recordType());
		assertEquals(74, list.get(0).humidityPercent());
		assertEquals("FORECAST", list.get(1).recordType());
		assertFalse(list.get(1).alert());
		assertTrue(list.get(2).alert());
		assertEquals("HEAVY_RAIN", list.get(2).warningLevel());
	}

	@Test
	void imdAdapterRemainsDisabledByDefaultWithoutPermissionsAndParsesSafely() throws Exception {
		AppProperties props = new AppProperties();
		ResilientHttpClientHelper helper = new ResilientHttpClientHelper(RestClient.builder(), props);
		ImdWeatherAdapter imd = new ImdWeatherAdapter(props, helper);

		assertFalse(imd.isEnabled());
		assertTrue(imd.parseImdPayload(null, "Karnataka", "Mysuru", BigDecimal.ONE, BigDecimal.ONE).isEmpty());

		JsonNode imdSample = mapper.readTree("""
				{"data":[{"station_id":"43291","date":"2026-12-05","min_temp":"18","max_temp":"30","humidity":70,"weather":"Partly Cloudy","warning":"Heavy Rain Likely"}]}
				""");
		var parsed = imd.parseImdPayload(imdSample, "Karnataka", "Mysuru", BigDecimal.ONE, BigDecimal.ONE);
		assertEquals(1, parsed.size());
		assertTrue(parsed.get(0).alert());
		assertEquals(ImdWeatherAdapter.PROVIDER_CODE, parsed.get(0).sourceProvider());
	}
}
