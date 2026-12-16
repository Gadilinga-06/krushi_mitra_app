package com.krushimitra.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.krushimitra.config.AppProperties;
import com.krushimitra.dto.ExternalDiseaseAnalysisDto;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

class DiseaseAiAdaptersTest {

	private final ObjectMapper objectMapper = new ObjectMapper();

	@Test
	void adaptersRemainDisabledByDefaultWithoutApiKeys() {
		AppProperties props = new AppProperties();
		PlantIdDiseaseAdapter plantId = new PlantIdDiseaseAdapter(props, null);
		HuggingFacePlantDiseaseAdapter hf = new HuggingFacePlantDiseaseAdapter(props, null);

		assertFalse(plantId.isEnabled());
		assertFalse(hf.isEnabled());
	}

	@Test
	void plantIdParsesDiseaseCandidatesAndDetectedCrop() throws Exception {
		PlantIdDiseaseAdapter adapter = new PlantIdDiseaseAdapter(new AppProperties(), null);
		String payload = """
				{
				  "result": {
				    "is_plant": { "probability": 0.96 },
				    "is_healthy": { "probability": 0.14 },
				    "classification": {
				      "suggestions": [ { "name": "Oryza sativa", "probability": 0.89 } ]
				    },
				    "disease": {
				      "suggestions": [
				        {
				          "name": "Rice Blast",
				          "probability": 0.78,
				          "details": { "description": "Fungal spindle-shaped leaf lesions." }
				        },
				        {
				          "name": "Brown Spot",
				          "probability": 0.19,
				          "details": { "description": "Circular brown spots." }
				        }
				      ]
				    }
				  }
				}
				""";
		JsonNode root = objectMapper.readTree(payload);
		ExternalDiseaseAnalysisDto result = adapter.parseResponse(root, new BigDecimal("0.55"));

		assertTrue(result.imageQualityOk());
		assertFalse(result.inconclusive());
		assertEquals("Oryza sativa", result.detectedCropName());
		assertEquals(2, result.candidates().size());
		assertEquals("Rice Blast", result.candidates().get(0).name());
		assertEquals(new BigDecimal("78.00"), result.candidates().get(0).confidencePercent());
	}

	@Test
	void plantIdRejectsNonPlantImageAsInconclusive() throws Exception {
		PlantIdDiseaseAdapter adapter = new PlantIdDiseaseAdapter(new AppProperties(), null);
		String payload = """
				{ "result": { "is_plant": { "probability": 0.12 } } }
				""";
		ExternalDiseaseAnalysisDto result = adapter.parseResponse(objectMapper.readTree(payload), new BigDecimal("0.55"));

		assertFalse(result.imageQualityOk());
		assertTrue(result.inconclusive());
		assertTrue(result.candidates().isEmpty());
	}

	@Test
	void huggingFaceVitParsesTopPredictionsAndMarksLowConfidenceInconclusive() throws Exception {
		HuggingFacePlantDiseaseAdapter adapter = new HuggingFacePlantDiseaseAdapter(new AppProperties(), null);
		String highConfidencePayload = """
				[
				  { "label": "Rice___Leaf_Blast", "score": 0.81 },
				  { "label": "Rice___Brown_Spot", "score": 0.12 },
				  { "label": "Rice___Healthy", "score": 0.05 }
				]
				""";
		ExternalDiseaseAnalysisDto confident = adapter.parseResponse(
				objectMapper.readTree(highConfidencePayload), new BigDecimal("0.55"));

		assertFalse(confident.inconclusive());
		assertEquals("Rice", confident.detectedCropName());
		assertEquals("Rice — Leaf Blast", confident.candidates().get(0).name());
		assertEquals(new BigDecimal("5.00"), confident.healthyProbabilityPercent());

		String lowConfidencePayload = """
				[
				  { "label": "Rice___Leaf_Blast", "score": 0.31 },
				  { "label": "Rice___Healthy", "score": 0.28 }
				]
				""";
		ExternalDiseaseAnalysisDto unclear = adapter.parseResponse(
				objectMapper.readTree(lowConfidencePayload), new BigDecimal("0.55"));

		assertTrue(unclear.inconclusive());
	}
}
