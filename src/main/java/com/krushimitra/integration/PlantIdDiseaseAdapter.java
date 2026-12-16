package com.krushimitra.integration;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.krushimitra.config.AppProperties;
import com.krushimitra.dto.DiseaseDiagnosisCandidate;
import com.krushimitra.dto.ExternalDiseaseAnalysisDto;

import tools.jackson.databind.JsonNode;

/**
 * Adapter for Kindwise Plant.id / Crop.health v3 API.
 * Disabled by default unless DISEASE_PLANTID_ENABLED=true and DISEASE_AI_KEY is configured.
 */
@Component
public class PlantIdDiseaseAdapter implements DiseaseAiProviderAdapter {

	public static final String PROVIDER_CODE = "KINDWISE_PLANT_ID";

	private final AppProperties appProperties;
	private final ResilientHttpClientHelper httpHelper;

	public PlantIdDiseaseAdapter(AppProperties appProperties, ResilientHttpClientHelper httpHelper) {
		this.appProperties = appProperties;
		this.httpHelper = httpHelper;
	}

	@Override
	public String getProviderCode() {
		return PROVIDER_CODE;
	}

	@Override
	public String getModelVersion() {
		return "v3-health";
	}

	@Override
	public boolean isEnabled() {
		var cfg = appProperties.getIntegrations();
		return cfg.isDiseasePlantidEnabled()
				&& ExternalCredentialSanitizer.sanitizeValue(cfg.getDiseaseAiUrl()) != null
				&& cfg.resolvePlantIdApiKey() != null;
	}

	@Override
	public ExternalDiseaseAnalysisDto analyze(
			byte[] imageBytes,
			String mimeType,
			String selectedCropName,
			String symptomsNotes,
			BigDecimal minConfidenceThreshold) {
		var cfg = appProperties.getIntegrations();
		String baseUrl = ExternalCredentialSanitizer.sanitizeValue(cfg.getDiseaseAiUrl());
		String apiKey = cfg.resolvePlantIdApiKey();
		if (baseUrl == null || apiKey == null) {
			throw new com.krushimitra.exception.ExternalApiException(
					PROVIDER_CODE, "POST", String.valueOf(baseUrl), 401,
					com.krushimitra.exception.ExternalApiException.ErrorCategory.MISCONFIGURED, "",
					"Kindwise Plant.id API key (DISEASE_PLANTID_KEY) is missing or invalid.", null);
		}
		String dataUri = "data:" + mimeType + ";base64," + Base64.getEncoder().encodeToString(imageBytes);
		Map<String, Object> body = Map.of(
				"images", List.of(dataUri),
				"health", "all",
				"similar_images", false
		);

		JsonNode response = httpHelper.executeRequest(PROVIDER_CODE, "POST", baseUrl, () ->
				httpHelper.client().post()
						.uri(baseUrl + "?details=common_names,description,treatment")
						.contentType(MediaType.APPLICATION_JSON)
						.header("Api-Key", apiKey)
						.body(body)
						.retrieve()
						.body(JsonNode.class)
		);
		return parseResponse(response, minConfidenceThreshold);
	}

	ExternalDiseaseAnalysisDto parseResponse(JsonNode root, BigDecimal minConfidenceThreshold) {
		if (root == null || root.path("result").isMissingNode()) {
			return new ExternalDiseaseAnalysisDto(
					PROVIDER_CODE, getModelVersion(), false, false, null, null,
					List.of(), true, "AI service returned an empty response.");
		}
		JsonNode result = root.path("result");
		double isPlantProb = result.path("is_plant").path("probability").asDouble(1.0);
		if (isPlantProb < 0.50) {
			return new ExternalDiseaseAnalysisDto(
					PROVIDER_CODE, getModelVersion(), false, false, null, null,
					List.of(), true,
					"Image does not clearly show a plant or leaf. Please upload a clear close-up crop photo.");
		}

		String detectedCrop = null;
		JsonNode cropSuggestions = result.path("classification").path("suggestions");
		if (cropSuggestions.isArray() && !cropSuggestions.isEmpty()) {
			detectedCrop = cropSuggestions.get(0).path("name").asString(null);
		}

		BigDecimal healthyPct = null;
		if (!result.path("is_healthy").isMissingNode()) {
			double healthyProb = result.path("is_healthy").path("probability").asDouble(0.0);
			healthyPct = BigDecimal.valueOf(healthyProb * 100.0).setScale(2, RoundingMode.HALF_UP);
		}

		List<DiseaseDiagnosisCandidate> candidates = new ArrayList<>();
		JsonNode diseases = result.path("disease").path("suggestions");
		if (diseases.isArray()) {
			for (JsonNode d : diseases) {
				double prob = d.path("probability").asDouble(0.0);
				BigDecimal pct = BigDecimal.valueOf(prob * 100.0).setScale(2, RoundingMode.HALF_UP);
				String name = d.path("name").asString("Unknown condition");
				String desc = d.path("details").path("description").asString("");
				candidates.add(new DiseaseDiagnosisCandidate(name, pct, desc, false));
			}
		}

		if (healthyPct != null && healthyPct.compareTo(new BigDecimal("70.00")) >= 0 && candidates.isEmpty()) {
			candidates.add(new DiseaseDiagnosisCandidate(
					"Healthy Crop Foliage", healthyPct, "No significant disease lesions detected.", true));
		}

		BigDecimal thresholdPct = minConfidenceThreshold.multiply(BigDecimal.valueOf(100));
		boolean inconclusive = candidates.isEmpty() || candidates.get(0).confidencePercent().compareTo(thresholdPct) < 0;
		String message = inconclusive
				? "Confidence is below threshold or image was unclear. Please request Agricultural Advisor review."
				: "AI possibilities generated. Confirm with verified guidance or an Agricultural Advisor.";

		return new ExternalDiseaseAnalysisDto(
				PROVIDER_CODE, getModelVersion(), true, true, detectedCrop,
				healthyPct, candidates, inconclusive, message
		);
	}
}
