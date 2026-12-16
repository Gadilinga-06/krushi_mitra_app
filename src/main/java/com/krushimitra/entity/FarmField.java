package com.krushimitra.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "fields")
public class FarmField extends TenantAwareEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "farm_id", nullable = false)
	private Farm farm;

	@Column(name = "name", nullable = false, length = 120)
	private String name;

	@Column(name = "area_acres", nullable = false, precision = 10, scale = 2)
	private BigDecimal areaAcres;

	@Column(name = "area_unit", nullable = false, length = 20)
	private String areaUnit = "ACRE";

	@Column(name = "soil_type", nullable = false, length = 80)
	private String soilType;

	@Column(name = "soil_ph", precision = 4, scale = 2)
	private BigDecimal soilPh;

	@Column(name = "irrigation_type", length = 80)
	private String irrigationType;

	@Column(name = "water_availability", length = 60)
	private String waterAvailability;

	@Column(name = "survey_number", length = 80)
	private String surveyNumber;

	@Column(name = "notes", columnDefinition = "TEXT")
	private String notes;

	@Column(name = "archived", nullable = false)
	private boolean archived = false;

	public Farm getFarm() {
		return farm;
	}

	public void setFarm(Farm farm) {
		this.farm = farm;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public BigDecimal getAreaAcres() {
		return areaAcres;
	}

	public void setAreaAcres(BigDecimal areaAcres) {
		this.areaAcres = areaAcres;
	}

	public String getSoilType() {
		return soilType;
	}

	public void setSoilType(String soilType) {
		this.soilType = soilType;
	}

	public BigDecimal getSoilPh() {
		return soilPh;
	}

	public void setSoilPh(BigDecimal soilPh) {
		this.soilPh = soilPh;
	}

	public String getIrrigationType() {
		return irrigationType;
	}

	public void setIrrigationType(String irrigationType) {
		this.irrigationType = irrigationType;
	}

	public String getSurveyNumber() {
		return surveyNumber;
	}

	public void setSurveyNumber(String surveyNumber) {
		this.surveyNumber = surveyNumber;
	}

	public String getAreaUnit() {
		return areaUnit;
	}

	public void setAreaUnit(String areaUnit) {
		this.areaUnit = areaUnit;
	}

	public String getWaterAvailability() {
		return waterAvailability;
	}

	public void setWaterAvailability(String waterAvailability) {
		this.waterAvailability = waterAvailability;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public boolean isArchived() {
		return archived;
	}

	public void setArchived(boolean archived) {
		this.archived = archived;
	}
}
