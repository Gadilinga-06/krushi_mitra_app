package com.krushimitra.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class FieldRequest {

	@NotBlank(message = "Field name is required")
	@Size(max = 120)
	private String name;

	@Size(max = 80)
	private String surveyNumber;

	@NotNull(message = "Field area is required")
	@DecimalMin(value = "0.01", message = "Field area must be greater than 0")
	private BigDecimal areaAcres;

	@NotBlank
	private String areaUnit = "ACRE";

	@NotBlank(message = "Soil type is required")
	@Size(max = 80)
	private String soilType = "Red Loam";

	@DecimalMin(value = "3.0", message = "Soil pH must be between 3.0 and 10.0")
	@DecimalMax(value = "10.0", message = "Soil pH must be between 3.0 and 10.0")
	private BigDecimal soilPh;

	@Size(max = 80)
	private String irrigationType = "Rainfed";

	@Size(max = 60)
	private String waterAvailability = "Seasonal";

	private String notes;

	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public String getSurveyNumber() { return surveyNumber; }
	public void setSurveyNumber(String surveyNumber) { this.surveyNumber = surveyNumber; }
	public BigDecimal getAreaAcres() { return areaAcres; }
	public void setAreaAcres(BigDecimal areaAcres) { this.areaAcres = areaAcres; }
	public String getAreaUnit() { return areaUnit; }
	public void setAreaUnit(String areaUnit) { this.areaUnit = areaUnit; }
	public String getSoilType() { return soilType; }
	public void setSoilType(String soilType) { this.soilType = soilType; }
	public BigDecimal getSoilPh() { return soilPh; }
	public void setSoilPh(BigDecimal soilPh) { this.soilPh = soilPh; }
	public String getIrrigationType() { return irrigationType; }
	public void setIrrigationType(String irrigationType) { this.irrigationType = irrigationType; }
	public String getWaterAvailability() { return waterAvailability; }
	public void setWaterAvailability(String waterAvailability) { this.waterAvailability = waterAvailability; }
	public String getNotes() { return notes; }
	public void setNotes(String notes) { this.notes = notes; }
}
