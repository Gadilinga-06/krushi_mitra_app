package com.krushimitra.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import com.krushimitra.config.AppProperties;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

class DataGovMarketAdapterTest {

	private final ObjectMapper mapper = new ObjectMapper();

	@Test
	void parsesValidDataGovRecordsAndSkipsIncompleteRows() throws Exception {
		AppProperties props = new AppProperties();
		ResilientHttpClientHelper helper = new ResilientHttpClientHelper(RestClient.builder(), props);
		DataGovMarketAdapter adapter = new DataGovMarketAdapter(props, helper);

		assertFalse(adapter.isEnabled());

		String json = """
				{
				  "records": [
				    {
				      "state": "Karnataka",
				      "district": "Mandya",
				      "market": "Mandya APMC",
				      "commodity": "Ragi (Finger Millet)",
				      "variety": "Local",
				      "grade": "FAQ",
				      "min_price": "3200",
				      "max_price": "3800",
				      "modal_price": "3550",
				      "arrival_date": "05/12/2026"
				    },
				    {
				      "state": "Karnataka",
				      "district": "Mysuru",
				      "market": "Mysuru APMC",
				      "commodity": "Tomato",
				      "modal_price": "NA",
				      "arrival_date": "05/12/2026"
				    }
				  ]
				}
				""";
		JsonNode root = mapper.readTree(json);
		var parsed = adapter.parsePayload(root);

		assertEquals(1, parsed.size());
		var row = parsed.get(0);
		assertEquals("Karnataka", row.state());
		assertEquals("Mandya APMC", row.marketName());
		assertEquals(new BigDecimal("3550"), row.modalPrice());
		assertEquals(LocalDate.of(2026, 12, 5), row.priceDate());
		assertEquals(DataGovMarketAdapter.PROVIDER_CODE, row.dataSource());
		assertTrue(adapter.parsePayload(mapper.readTree("{}")).isEmpty());
	}
}
