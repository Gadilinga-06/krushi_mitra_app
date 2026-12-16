package com.krushimitra.dto;

import java.math.BigDecimal;

public record AiProviderSettingsDto(
		String providerCode,
		boolean identificationEnabled,
		BigDecimal confidenceThreshold,
		boolean plantIdKeyConfigured,
		boolean huggingFaceKeyConfigured
) {
}
