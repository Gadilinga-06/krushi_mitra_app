package com.krushimitra.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CropRequest {

	@NotBlank(message = "English crop name is required")
	@Size(max = 120)
	private String nameEn;

	@Size(max = 120)
	private String nameKn;

	@NotBlank(message = "Category is required")
	@Size(max = 80)
	private String category;

	@NotBlank(message = "Season is required")
	@Size(max = 50)
	private String season;

	@Min(value = 1, message = "Duration must be at least 1 day")
	private int durationDays = 90;

	@Size(max = 255)
	private String suitableSoilTypes;

	@Size(max = 60)
	private String waterRequirement;

	private Integer minTempCelsius;
	private Integer maxTempCelsius;
	private String description;
	private String fertilizerGuidance;
	private String irrigationGuidance;
	@Size(max = 200)
	private String guidanceSource = "General Agronomic Reference";

	public String getNameEn() { return nameEn; }
	public void setNameEn(String nameEn) { this.nameEn = nameEn; }
	public String getNameKn() { return nameKn; }
	public void setNameKn(String nameKn) { this.nameKn = nameKn; }
	public String getCategory() { return category; }
	public void setCategory(String category) { this.category = category; }
	public String getSeason() { return season; }
	public void setSeason(String season) { this.season = season; }
	public int getDurationDays() { return durationDays; }
	public void setDurationDays(int durationDays) { this.durationDays = durationDays; }
	public String getSuitableSoilTypes() { return suitableSoilTypes; }
	public void setSuitableSoilTypes(String suitableSoilTypes) { this.suitableSoilTypes = suitableSoilTypes; }
	public String getWaterRequirement() { return waterRequirement; }
	public void setWaterRequirement(String waterRequirement) { this.waterRequirement = waterRequirement; }
	public String getFertilizerGuidance() { return fertilizerGuidance; }
	public void setFertilizerGuidance(String fertilizerGuidance) { this.fertilizerGuidance = fertilizerGuidance; }
	public String getIrrigationGuidance() { return irrigationGuidance; }
	public void setIrrigationGuidance(String irrigationGuidance) { this.irrigationGuidance = irrigationGuidance; }
	public Integer getMinTempCelsius() { return minTempCelsius; }
	public void setMinTempCelsius(Integer minTempCelsius) { this.minTempCelsius = minTempCelsius; }
	public Integer getMaxTempCelsius() { return maxTempCelsius; }
	public void setMaxTempCelsius(Integer maxTempCelsius) { this.maxTempCelsius = maxTempCelsius; }
	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }
	public String getGuidanceSource() { return guidanceSource; }
	public void setGuidanceSource(String guidanceSource) { this.guidanceSource = guidanceSource; }
}
