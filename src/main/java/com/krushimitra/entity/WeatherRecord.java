package com.krushimitra.entity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "weather_records")
public class WeatherRecord extends BaseEntity {

	@Column(name = "location_key", nullable = false, length = 120)
	private String locationKey;

	@Column(name = "district", length = 120)
	private String district;

	@Column(name = "state", length = 80)
	private String state;

	@Column(name = "latitude", nullable = false, precision = 10, scale = 7)
	private BigDecimal latitude;

	@Column(name = "longitude", nullable = false, precision = 10, scale = 7)
	private BigDecimal longitude;

	@Column(name = "recorded_at", nullable = false)
	private Instant recordedAt;

	@Column(name = "forecast_date")
	private LocalDate forecastDate;

	@Column(name = "record_type", nullable = false, length = 20)
	private String recordType = "OBSERVATION";

	@Column(name = "temperature_celsius", precision = 5, scale = 2)
	private BigDecimal temperatureCelsius;

	@Column(name = "min_temp_celsius", precision = 5, scale = 2)
	private BigDecimal minTempCelsius;

	@Column(name = "max_temp_celsius", precision = 5, scale = 2)
	private BigDecimal maxTempCelsius;

	@Column(name = "humidity_percent")
	private Integer humidityPercent;

	@Column(name = "rainfall_mm", precision = 7, scale = 2)
	private BigDecimal rainfallMm = BigDecimal.ZERO;

	@Column(name = "wind_speed_kmh", precision = 6, scale = 2)
	private BigDecimal windSpeedKmh;

	@Column(name = "wind_direction", length = 30)
	private String windDirection;

	@Column(name = "weather_condition", length = 100)
	private String weatherCondition;

	@Column(name = "advisory_message", columnDefinition = "TEXT")
	private String advisoryMessage;

	@Column(name = "source_provider", nullable = false, length = 80)
	private String sourceProvider;

	@Column(name = "retrieved_at", nullable = false)
	private Instant retrievedAt = Instant.now();

	@Column(name = "source_identifier", length = 120)
	private String sourceIdentifier;

	@Column(name = "freshness_status", nullable = false, length = 20)
	private String freshnessStatus = "FRESH";

	@Column(name = "is_alert", nullable = false)
	private boolean alert = false;

	@Column(name = "warning_level", length = 30)
	private String warningLevel;

	public String getLocationKey() {
		return locationKey;
	}

	public void setLocationKey(String locationKey) {
		this.locationKey = locationKey;
	}

	public String getDistrict() {
		return district;
	}

	public void setDistrict(String district) {
		this.district = district;
	}

	public String getState() {
		return state;
	}

	public void setState(String state) {
		this.state = state;
	}

	public BigDecimal getLatitude() {
		return latitude;
	}

	public void setLatitude(BigDecimal latitude) {
		this.latitude = latitude;
	}

	public BigDecimal getLongitude() {
		return longitude;
	}

	public void setLongitude(BigDecimal longitude) {
		this.longitude = longitude;
	}

	public Instant getRecordedAt() {
		return recordedAt;
	}

	public void setRecordedAt(Instant recordedAt) {
		this.recordedAt = recordedAt;
	}

	public LocalDate getForecastDate() {
		return forecastDate;
	}

	public void setForecastDate(LocalDate forecastDate) {
		this.forecastDate = forecastDate;
	}

	public BigDecimal getTemperatureCelsius() {
		return temperatureCelsius;
	}

	public void setTemperatureCelsius(BigDecimal temperatureCelsius) {
		this.temperatureCelsius = temperatureCelsius;
	}

	public BigDecimal getMinTempCelsius() {
		return minTempCelsius;
	}

	public void setMinTempCelsius(BigDecimal minTempCelsius) {
		this.minTempCelsius = minTempCelsius;
	}

	public BigDecimal getMaxTempCelsius() {
		return maxTempCelsius;
	}

	public void setMaxTempCelsius(BigDecimal maxTempCelsius) {
		this.maxTempCelsius = maxTempCelsius;
	}

	public Integer getHumidityPercent() {
		return humidityPercent;
	}

	public void setHumidityPercent(Integer humidityPercent) {
		this.humidityPercent = humidityPercent;
	}

	public BigDecimal getRainfallMm() {
		return rainfallMm;
	}

	public void setRainfallMm(BigDecimal rainfallMm) {
		this.rainfallMm = rainfallMm;
	}

	public BigDecimal getWindSpeedKmh() {
		return windSpeedKmh;
	}

	public void setWindSpeedKmh(BigDecimal windSpeedKmh) {
		this.windSpeedKmh = windSpeedKmh;
	}

	public String getWeatherCondition() {
		return weatherCondition;
	}

	public void setWeatherCondition(String weatherCondition) {
		this.weatherCondition = weatherCondition;
	}

	public String getAdvisoryMessage() {
		return advisoryMessage;
	}

	public void setAdvisoryMessage(String advisoryMessage) {
		this.advisoryMessage = advisoryMessage;
	}

	public String getSourceProvider() {
		return sourceProvider;
	}

	public void setSourceProvider(String sourceProvider) {
		this.sourceProvider = sourceProvider;
	}

	public boolean isAlert() {
		return alert;
	}

	public void setAlert(boolean alert) {
		this.alert = alert;
	}

	public String getRecordType() {
		return recordType;
	}

	public void setRecordType(String recordType) {
		this.recordType = recordType;
	}

	public String getWindDirection() {
		return windDirection;
	}

	public void setWindDirection(String windDirection) {
		this.windDirection = windDirection;
	}

	public Instant getRetrievedAt() {
		return retrievedAt;
	}

	public void setRetrievedAt(Instant retrievedAt) {
		this.retrievedAt = retrievedAt;
	}

	public String getSourceIdentifier() {
		return sourceIdentifier;
	}

	public void setSourceIdentifier(String sourceIdentifier) {
		this.sourceIdentifier = sourceIdentifier;
	}

	public String getFreshnessStatus() {
		return freshnessStatus;
	}

	public void setFreshnessStatus(String freshnessStatus) {
		this.freshnessStatus = freshnessStatus;
	}

	public String getWarningLevel() {
		return warningLevel;
	}

	public void setWarningLevel(String warningLevel) {
		this.warningLevel = warningLevel;
	}
}
