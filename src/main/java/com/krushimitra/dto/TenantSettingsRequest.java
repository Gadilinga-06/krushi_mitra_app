package com.krushimitra.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Tenant-specific organization metadata and JSON configuration settings.
 */
public class TenantSettingsRequest {

	@NotBlank(message = "Organization name is required")
	@Size(min = 3, max = 150)
	private String name;

	@NotBlank(message = "Organization type is required")
	@Size(max = 50)
	private String organizationType;

	@Email(message = "Enter a valid contact email")
	private String contactEmail;

	@Size(max = 20)
	private String contactPhone;

	@Size(max = 80)
	private String state;

	@Size(max = 80)
	private String district;

	@Size(max = 16)
	private String defaultLanguage = "kn";

	private boolean weatherAlertsEnabled = true;

	private boolean marketAlertsEnabled = true;

	@Size(max = 30)
	private String supportHelpline;

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getOrganizationType() {
		return organizationType;
	}

	public void setOrganizationType(String organizationType) {
		this.organizationType = organizationType;
	}

	public String getContactEmail() {
		return contactEmail;
	}

	public void setContactEmail(String contactEmail) {
		this.contactEmail = contactEmail;
	}

	public String getContactPhone() {
		return contactPhone;
	}

	public void setContactPhone(String contactPhone) {
		this.contactPhone = contactPhone;
	}

	public String getState() {
		return state;
	}

	public void setState(String state) {
		this.state = state;
	}

	public String getDistrict() {
		return district;
	}

	public void setDistrict(String district) {
		this.district = district;
	}

	public String getDefaultLanguage() {
		return defaultLanguage;
	}

	public void setDefaultLanguage(String defaultLanguage) {
		this.defaultLanguage = defaultLanguage;
	}

	public boolean isWeatherAlertsEnabled() {
		return weatherAlertsEnabled;
	}

	public void setWeatherAlertsEnabled(boolean weatherAlertsEnabled) {
		this.weatherAlertsEnabled = weatherAlertsEnabled;
	}

	public boolean isMarketAlertsEnabled() {
		return marketAlertsEnabled;
	}

	public void setMarketAlertsEnabled(boolean marketAlertsEnabled) {
		this.marketAlertsEnabled = marketAlertsEnabled;
	}

	public String getSupportHelpline() {
		return supportHelpline;
	}

	public void setSupportHelpline(String supportHelpline) {
		this.supportHelpline = supportHelpline;
	}
}
