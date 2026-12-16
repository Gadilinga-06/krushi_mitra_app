package com.krushimitra.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for creating or updating SaaS subscription plans.
 */
public class SubscriptionPlanRequest {

	@NotBlank(message = "Plan code is required")
	@Pattern(regexp = "^[A-Za-z0-9_]{3,50}$", message = "Plan code must be 3-50 letters, numbers, or underscores")
	private String code;

	@NotBlank(message = "Plan name is required")
	@Size(min = 2, max = 120)
	private String name;

	@Size(max = 500)
	private String description;

	@NotNull(message = "Monthly price is required")
	@DecimalMin(value = "0.00", message = "Monthly price cannot be negative")
	private BigDecimal monthlyPrice = BigDecimal.ZERO;

	@NotNull(message = "Annual price is required")
	@DecimalMin(value = "0.00", message = "Annual price cannot be negative")
	private BigDecimal annualPrice = BigDecimal.ZERO;

	@Min(value = 1, message = "Max farmers must be at least 1")
	private int maxFarmers = 100;

	@Min(value = 1, message = "Max advisors must be at least 1")
	private int maxAdvisors = 10;

	@Min(value = 1, message = "Max farms per farmer must be at least 1")
	private int maxFarmsPerFarmer = 5;

	@Min(value = 0, message = "Max AI scans cannot be negative")
	private int maxAiScansPerMonth = 20;

	private boolean voiceAssistantEnabled = true;

	private boolean active = true;

	public String getCode() {
		return code;
	}

	public void setCode(String code) {
		this.code = code;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public BigDecimal getMonthlyPrice() {
		return monthlyPrice;
	}

	public void setMonthlyPrice(BigDecimal monthlyPrice) {
		this.monthlyPrice = monthlyPrice;
	}

	public BigDecimal getAnnualPrice() {
		return annualPrice;
	}

	public void setAnnualPrice(BigDecimal annualPrice) {
		this.annualPrice = annualPrice;
	}

	public int getMaxFarmers() {
		return maxFarmers;
	}

	public void setMaxFarmers(int maxFarmers) {
		this.maxFarmers = maxFarmers;
	}

	public int getMaxAdvisors() {
		return maxAdvisors;
	}

	public void setMaxAdvisors(int maxAdvisors) {
		this.maxAdvisors = maxAdvisors;
	}

	public int getMaxFarmsPerFarmer() {
		return maxFarmsPerFarmer;
	}

	public void setMaxFarmsPerFarmer(int maxFarmsPerFarmer) {
		this.maxFarmsPerFarmer = maxFarmsPerFarmer;
	}

	public int getMaxAiScansPerMonth() {
		return maxAiScansPerMonth;
	}

	public void setMaxAiScansPerMonth(int maxAiScansPerMonth) {
		this.maxAiScansPerMonth = maxAiScansPerMonth;
	}

	public boolean isVoiceAssistantEnabled() {
		return voiceAssistantEnabled;
	}

	public void setVoiceAssistantEnabled(boolean voiceAssistantEnabled) {
		this.voiceAssistantEnabled = voiceAssistantEnabled;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}
}
