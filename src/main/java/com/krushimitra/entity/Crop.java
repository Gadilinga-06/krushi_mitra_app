package com.krushimitra.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "crops")
public class Crop extends BaseEntity {

	@Column(name = "tenant_id")
	private Long tenantId;

	@Column(name = "name_en", nullable = false, length = 120)
	private String nameEn;

	@Column(name = "name_kn", length = 120)
	private String nameKn;

	@Column(name = "name_hi", length = 120)
	private String nameHi;

	@Column(name = "category", nullable = false, length = 80)
	private String category;

	@Column(name = "season", nullable = false, length = 50)
	private String season;

	@Column(name = "duration_days", nullable = false)
	private int durationDays;

	@Column(name = "suitable_soil_types", length = 255)
	private String suitableSoilTypes;

	@Column(name = "water_requirement", length = 60)
	private String waterRequirement;

	@Column(name = "min_temp_celsius")
	private Integer minTempCelsius;

	@Column(name = "max_temp_celsius")
	private Integer maxTempCelsius;

	@Column(name = "description", columnDefinition = "TEXT")
	private String description;

	@Column(name = "fertilizer_guidance", columnDefinition = "TEXT")
	private String fertilizerGuidance;

	@Column(name = "irrigation_guidance", columnDefinition = "TEXT")
	private String irrigationGuidance;

	@Column(name = "guidance_source", nullable = false, length = 200)
	private String guidanceSource = "General Agronomic Reference";

	@Column(name = "active", nullable = false)
	private boolean active = true;

	public Long getTenantId() {
		return tenantId;
	}

	public void setTenantId(Long tenantId) {
		this.tenantId = tenantId;
	}

	public String getNameEn() {
		return nameEn;
	}

	public void setNameEn(String nameEn) {
		this.nameEn = nameEn;
	}

	public String getNameKn() {
		return nameKn;
	}

	public void setNameKn(String nameKn) {
		this.nameKn = nameKn;
	}

	public String getNameHi() {
		return nameHi;
	}

	public void setNameHi(String nameHi) {
		this.nameHi = nameHi;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public String getSeason() {
		return season;
	}

	public void setSeason(String season) {
		this.season = season;
	}

	public int getDurationDays() {
		return durationDays;
	}

	public void setDurationDays(int durationDays) {
		this.durationDays = durationDays;
	}

	public String getSuitableSoilTypes() {
		return suitableSoilTypes;
	}

	public void setSuitableSoilTypes(String suitableSoilTypes) {
		this.suitableSoilTypes = suitableSoilTypes;
	}

	public String getWaterRequirement() {
		return waterRequirement;
	}

	public void setWaterRequirement(String waterRequirement) {
		this.waterRequirement = waterRequirement;
	}

	public String getFertilizerGuidance() {
		return fertilizerGuidance;
	}

	public void setFertilizerGuidance(String fertilizerGuidance) {
		this.fertilizerGuidance = fertilizerGuidance;
	}

	public String getIrrigationGuidance() {
		return irrigationGuidance;
	}

	public void setIrrigationGuidance(String irrigationGuidance) {
		this.irrigationGuidance = irrigationGuidance;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

	public Integer getMinTempCelsius() {
		return minTempCelsius;
	}

	public void setMinTempCelsius(Integer minTempCelsius) {
		this.minTempCelsius = minTempCelsius;
	}

	public Integer getMaxTempCelsius() {
		return maxTempCelsius;
	}

	public void setMaxTempCelsius(Integer maxTempCelsius) {
		this.maxTempCelsius = maxTempCelsius;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getGuidanceSource() {
		return guidanceSource;
	}

	public void setGuidanceSource(String guidanceSource) {
		this.guidanceSource = guidanceSource;
	}
}
