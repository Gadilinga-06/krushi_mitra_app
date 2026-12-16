package com.krushimitra.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.krushimitra.config.AppProperties;

import tools.jackson.databind.ObjectMapper;

class ExternalAgronomyLlmAdapterTest {

	private final ObjectMapper objectMapper = new ObjectMapper();

	@Test
	void disabledByDefaultAndParsesMockedGeminiPayload() throws Exception {
		ExternalAgronomyLlmAdapter adapter = new ExternalAgronomyLlmAdapter(new AppProperties(), null);
		assertFalse(adapter.isEnabled());

		String payload = """
				{
				  "candidates": [
				    {
				      "content": {
				        "parts": [
				          { "text": "Use certified seeds and consult your local KVK for dosage." }
				        ]
				      }
				    }
				  ]
				}
				""";
		String reply = adapter.parseGeminiReply(objectMapper.readTree(payload));
		assertEquals("Use certified seeds and consult your local KVK for dosage.", reply);
		assertNull(adapter.parseGeminiReply(objectMapper.readTree("{}")));
	}
}
