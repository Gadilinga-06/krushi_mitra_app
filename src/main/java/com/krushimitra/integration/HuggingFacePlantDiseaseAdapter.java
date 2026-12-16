package com.krushimitra.integration;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.krushimitra.config.AppProperties;
import com.krushimitra.dto.DiseaseDiagnosisCandidate;
import com.krushimitra.dto.ExternalDiseaseAnalysisDto;

import tools.jackson.databind.JsonNode;

/**
 * Adapter for Hugging Face / self-hosted open-source plant disease ViT models
 * (e.g., wambugu71/crop_leaf_diseases_vit, MIT license).
 * Disabled by default unless DISEASE_HF_ENABLED=true and DISEASE_AI_KEY is configured.
 */
@Component
public class HuggingFacePlantDiseaseAdapter implements DiseaseAiProviderAdapter {

	public static final String PROVIDER_CODE = "HUGGINGFACE_VIT";

	private final AppProperties appProperties;
	private final ResilientHttpClientHelper httpHelper;

	public HuggingFacePlantDiseaseAdapter(AppProperties appProperties, ResilientHttpClientHelper httpHelper) {
		this.appProperties = appProperties;
		this.httpHelper = httpHelper;
	}

	@Override
	public String getProviderCode() {
		return PROVIDER_CODE;
	}

	@Override
	public String getModelVersion() {
		return "crop_leaf_diseases_vit";
	}

	@Override
	public boolean isEnabled() {
		var cfg = appProperties.getIntegrations();
		return cfg.isDiseaseHfEnabled()
				&& ExternalCredentialSanitizer.sanitizeValue(cfg.getDiseaseHfUrl()) != null
				&& cfg.resolveHuggingFaceApiKey() != null;
	}

	@Override
	public ExternalDiseaseAnalysisDto analyze(
			byte[] imageBytes,
			String mimeType,
			String selectedCropName,
			String symptomsNotes,
			BigDecimal minConfidenceThreshold) {
		var cfg = appProperties.getIntegrations();
		String endpoint = ExternalCredentialSanitizer.sanitizeValue(cfg.getDiseaseHfUrl());
		String token = cfg.resolveHuggingFaceApiKey();
		if (endpoint == null || token == null) {
			throw new com.krushimitra.exception.ExternalApiException(
					PROVIDER_CODE, "POST", String.valueOf(endpoint), 401,
					com.krushimitra.exception.ExternalApiException.ErrorCategory.MISCONFIGURED, "",
					"Hugging Face token (DISEASE_HF_KEY) is missing or invalid.", null);
		}
		JsonNode response = httpHelper.executeRequest(PROVIDER_CODE, "POST", endpoint, () ->
				httpHelper.client().post()
						.uri(endpoint)
						.contentType(MediaType.parseMediaType(mimeType))
						.header("Authorization", "Bearer " + token)
						.body(imageBytes)
						.retrieve()
						.body(JsonNode.class)
		);
		return parseResponse(response, minConfidenceThreshold);
	}

	ExternalDiseaseAnalysisDto parseResponse(JsonNode root, BigDecimal minConfidenceThreshold) {
		if (root == null || !root.isArray() || root.isEmpty()) {
			return new ExternalDiseaseAnalysisDto(
					PROVIDER_CODE, getModelVersion(), false, false, null, null,
					List.of(), true, "Model returned no classification predictions.");
		}

		List<DiseaseDiagnosisCandidate> candidates = new ArrayList<>();
		BigDecimal healthyPct = null;
		String detectedCrop = null;

		for (JsonNode item : root) {
			String rawLabel = item.path("label").asString("").trim();
			double score = item.path("score").asDouble(0.0);
			if (rawLabel.isEmpty()) {
				continue;
			}
			String normalizedName = rawLabel.replace("___", " — ").replace("_", " ").trim();
			boolean isHealthy = normalizedName.toLowerCase().contains("healthy");
			BigDecimal pct = BigDecimal.valueOf(score * 100.0).setScale(2, RoundingMode.HALF_UP);
			if (detectedCrop == null && rawLabel.contains("___")) {
				detectedCrop = rawLabel.substring(0, rawLabel.indexOf("___")).replace("_", " ");
			}
			if (isHealthy && healthyPct == null) {
				healthyPct = pct;
			}
			candidates.add(new DiseaseDiagnosisCandidate(normalizedName, pct, "", isHealthy));
			if (candidates.size() >= 3) {
				break;
			}
		}

		BigDecimal thresholdPct = minConfidenceThreshold.multiply(BigDecimal.valueOf(100));
		boolean inconclusive = candidates.isEmpty() || candidates.get(0).confidencePercent().compareTo(thresholdPct) < 0;
		String message = inconclusive
				? "Low confidence classification. Please request Agricultural Advisor review."
				: "Top ViT model possibilities shown. Confirm with Agricultural Advisor guidance.";

		return new ExternalDiseaseAnalysisDto(
				PROVIDER_CODE, getModelVersion(), true, true, detectedCrop,
				healthyPct, candidates, inconclusive, message
		);
	}
}
