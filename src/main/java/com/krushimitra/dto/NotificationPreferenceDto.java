package com.krushimitra.dto;

public record NotificationPreferenceDto(
		boolean weatherAlertsEnabled,
		boolean marketAlertsEnabled,
		boolean cropRemindersEnabled,
		boolean schemeAlertsEnabled,
		boolean advisorAlertsEnabled,
		boolean financialAlertsEnabled,
		boolean emailEnabled,
		boolean smsEnabled,
		String preferredLanguage,
		boolean quietHoursEnabled,
		int quietStartHour,
		int quietEndHour,
		String frequencyMode
) {
}
