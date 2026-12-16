package com.krushimitra.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class NotificationPreferenceRequest {

	private boolean weatherAlertsEnabled = true;
	private boolean marketAlertsEnabled = true;
	private boolean cropRemindersEnabled = true;
	private boolean schemeAlertsEnabled = true;
	private boolean advisorAlertsEnabled = true;
	private boolean financialAlertsEnabled = true;
	private boolean emailEnabled = false;
	private boolean smsEnabled = false;

	@NotBlank
	@Size(max = 16)
	private String preferredLanguage = "kn";

	private boolean quietHoursEnabled = false;

	@Min(0)
	@Max(23)
	private int quietStartHour = 22;

	@Min(0)
	@Max(23)
	private int quietEndHour = 6;

	@NotBlank
	@Size(max = 20)
	private String frequencyMode = "IMMEDIATE";

	public boolean isWeatherAlertsEnabled() { return weatherAlertsEnabled; }
	public void setWeatherAlertsEnabled(boolean weatherAlertsEnabled) { this.weatherAlertsEnabled = weatherAlertsEnabled; }
	public boolean isMarketAlertsEnabled() { return marketAlertsEnabled; }
	public void setMarketAlertsEnabled(boolean marketAlertsEnabled) { this.marketAlertsEnabled = marketAlertsEnabled; }
	public boolean isCropRemindersEnabled() { return cropRemindersEnabled; }
	public void setCropRemindersEnabled(boolean cropRemindersEnabled) { this.cropRemindersEnabled = cropRemindersEnabled; }
	public boolean isSchemeAlertsEnabled() { return schemeAlertsEnabled; }
	public void setSchemeAlertsEnabled(boolean schemeAlertsEnabled) { this.schemeAlertsEnabled = schemeAlertsEnabled; }
	public boolean isAdvisorAlertsEnabled() { return advisorAlertsEnabled; }
	public void setAdvisorAlertsEnabled(boolean advisorAlertsEnabled) { this.advisorAlertsEnabled = advisorAlertsEnabled; }
	public boolean isFinancialAlertsEnabled() { return financialAlertsEnabled; }
	public void setFinancialAlertsEnabled(boolean financialAlertsEnabled) { this.financialAlertsEnabled = financialAlertsEnabled; }
	public boolean isEmailEnabled() { return emailEnabled; }
	public void setEmailEnabled(boolean emailEnabled) { this.emailEnabled = emailEnabled; }
	public boolean isSmsEnabled() { return smsEnabled; }
	public void setSmsEnabled(boolean smsEnabled) { this.smsEnabled = smsEnabled; }
	public String getPreferredLanguage() { return preferredLanguage; }
	public void setPreferredLanguage(String preferredLanguage) { this.preferredLanguage = preferredLanguage; }
	public boolean isQuietHoursEnabled() { return quietHoursEnabled; }
	public void setQuietHoursEnabled(boolean quietHoursEnabled) { this.quietHoursEnabled = quietHoursEnabled; }
	public int getQuietStartHour() { return quietStartHour; }
	public void setQuietStartHour(int quietStartHour) { this.quietStartHour = quietStartHour; }
	public int getQuietEndHour() { return quietEndHour; }
	public void setQuietEndHour(int quietEndHour) { this.quietEndHour = quietEndHour; }
	public String getFrequencyMode() { return frequencyMode; }
	public void setFrequencyMode(String frequencyMode) { this.frequencyMode = frequencyMode; }
}
