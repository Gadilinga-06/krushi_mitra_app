package com.krushimitra.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "subscription_plans")
public class SubscriptionPlan extends BaseEntity {

	@Column(name = "code", nullable = false, unique = true, length = 64)
	private String code;

	@Column(name = "name", nullable = false, length = 120)
	private String name;

	@Column(name = "description", length = 500)
	private String description;

	@Column(name = "monthly_price", nullable = false, precision = 10, scale = 2)
	private BigDecimal monthlyPrice = BigDecimal.ZERO;

	@Column(name = "annual_price", nullable = false, precision = 10, scale = 2)
	private BigDecimal annualPrice = BigDecimal.ZERO;

	@Column(name = "max_farmers", nullable = false)
	private int maxFarmers = 100;

	@Column(name = "max_advisors", nullable = false)
	private int maxAdvisors = 10;

	@Column(name = "max_farms_per_farmer", nullable = false)
	private int maxFarmsPerFarmer = 5;

	@Column(name = "max_ai_scans_per_month", nullable = false)
	private int maxAiScansPerMonth = 20;

	@Column(name = "voice_assistant_enabled", nullable = false)
	private boolean voiceAssistantEnabled = true;

	@Column(name = "active", nullable = false)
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
