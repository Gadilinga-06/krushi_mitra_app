package com.krushimitra.constants;

public enum NotificationCategory {
	WEATHER_ALERT("Weather Alerts"),
	HEAVY_RAIN_ALERT("Heavy Rainfall Alerts"),
	EXTREME_TEMP_ALERT("Extreme Temperature Alerts"),
	CROP_ACTIVITY_REMINDER("Crop Activity Reminders"),
	IRRIGATION_REMINDER("Irrigation Reminders"),
	SOWING_REMINDER("Sowing Reminders"),
	HARVEST_REMINDER("Harvest Reminders"),
	MARKET_PRICE_ALERT("Market Price Alerts"),
	GOVERNMENT_SCHEME_ANNOUNCEMENT("Government Scheme Announcements"),
	SCHEME_APPLICATION_STATUS("Scheme Application Updates"),
	ADVISOR_RESPONSE("Advisor Responses"),
	DISEASE_UPDATE("Disease Identification Updates"),
	FINANCIAL_REMINDER("Financial Reminders"),
	AGRICULTURAL_ANNOUNCEMENT("Agricultural Announcements"),
	ACCOUNT_SECURITY("Account Security");

	private final String displayLabel;

	NotificationCategory(String displayLabel) {
		this.displayLabel = displayLabel;
	}

	public String getDisplayLabel() {
		return displayLabel;
	}
}
