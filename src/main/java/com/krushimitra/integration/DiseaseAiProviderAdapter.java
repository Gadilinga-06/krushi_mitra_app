package com.krushimitra.integration;

import java.math.BigDecimal;

import com.krushimitra.dto.ExternalDiseaseAnalysisDto;

public interface DiseaseAiProviderAdapter {

	String getProviderCode();

	String getModelVersion();

	boolean isEnabled();

	ExternalDiseaseAnalysisDto analyze(
			byte[] imageBytes,
			String mimeType,
			String selectedCropName,
			String symptomsNotes,
			BigDecimal minConfidenceThreshold
	);
}
