package com.krushimitra.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

import com.krushimitra.config.AppProperties;

import tools.jackson.databind.ObjectMapper;

class MySchemeIntegrationAdapterTest {

	private final ObjectMapper objectMapper = new ObjectMapper();

	@Test
	void disabledByDefaultWithoutApiKeyAndParsesMockedSchemesJson() throws Exception {
		MySchemeIntegrationAdapter adapter = new MySchemeIntegrationAdapter(new AppProperties(), null);
		assertFalse(adapter.isEnabled());

		String json = """
				{
				  "schemes": [
				    {
				      "schemeCode": "PM_KISAN",
				      "schemeName": "PM-KISAN",
				      "ministry": "Ministry of Agriculture",
				      "state": "ALL",
				      "url": "https://pmkisan.gov.in/"
				    }
				  ]
				}
				""";
		var parsed = adapter.parseSchemesResponse(objectMapper.readTree(json));
		assertEquals(1, parsed.size());
		assertEquals("PM-KISAN", parsed.get(0).title());
		assertEquals("https://pmkisan.gov.in/", parsed.get(0).officialUrl());
	}
}
