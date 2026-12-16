package com.krushimitra.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "notification_preferences")
public class NotificationPreference extends TenantAwareEntity {

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@Column(name = "weather_alerts_enabled", nullable = false)
	private boolean weatherAlertsEnabled = true;

	@Column(name = "market_alerts_enabled", nullable = false)
	private boolean marketAlertsEnabled = true;

	@Column(name = "crop_reminders_enabled", nullable = false)
	private boolean cropRemindersEnabled = true;

	@Column(name = "scheme_alerts_enabled", nullable = false)
	private boolean schemeAlertsEnabled = true;

	@Column(name = "advisor_alerts_enabled", nullable = false)
	private boolean advisorAlertsEnabled = true;

	@Column(name = "financial_alerts_enabled", nullable = false)
	private boolean financialAlertsEnabled = true;

	@Column(name = "email_enabled", nullable = false)
	private boolean emailEnabled = false;

	@Column(name = "sms_enabled", nullable = false)
	private boolean smsEnabled = false;

	@Column(name = "preferred_language", nullable = false, length = 16)
	private String preferredLanguage = "kn";

	@Column(name = "quiet_hours_enabled", nullable = false)
	private boolean quietHoursEnabled = false;

	@Column(name = "quiet_start_hour", nullable = false)
	private int quietStartHour = 22;

	@Column(name = "quiet_end_hour", nullable = false)
	private int quietEndHour = 6;

	@Column(name = "frequency_mode", nullable = false, length = 20)
	private String frequencyMode = "IMMEDIATE";

	public User getUser() { return user; }
	public void setUser(User user) { this.user = user; }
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
