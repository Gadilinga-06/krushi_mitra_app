package com.krushimitra.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class AiProviderSettingsRequest {

	@NotBlank(message = "Provider code is required")
	private String providerCode = "NONE";

	private boolean identificationEnabled = false;

	@NotNull
	@DecimalMin(value = "0.10", message = "Threshold must be at least 0.10")
	@DecimalMax(value = "0.99", message = "Threshold cannot exceed 0.99")
	private BigDecimal confidenceThreshold = new BigDecimal("0.55");

	public String getProviderCode() { return providerCode; }
	public void setProviderCode(String providerCode) { this.providerCode = providerCode; }
	public boolean isIdentificationEnabled() { return identificationEnabled; }
	public void setIdentificationEnabled(boolean identificationEnabled) { this.identificationEnabled = identificationEnabled; }
	public BigDecimal getConfidenceThreshold() { return confidenceThreshold; }
	public void setConfidenceThreshold(BigDecimal confidenceThreshold) { this.confidenceThreshold = confidenceThreshold; }
}
