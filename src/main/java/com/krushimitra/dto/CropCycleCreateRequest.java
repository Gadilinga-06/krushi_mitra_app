package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class CropCycleCreateRequest {

	@NotNull(message = "Please select a field")
	private Long fieldId;

	@NotNull(message = "Please select a crop")
	private Long cropId;

	@NotBlank(message = "Season is required")
	private String season = "Kharif";

	@NotNull(message = "Sowing date is required")
	private LocalDate sowingDate;

	private LocalDate expectedHarvestDate;
	private String seedVariety;
	private BigDecimal seedQuantity;
	private String seedUnit = "KG";
	private BigDecimal expectedYieldQuintals;
	private String yieldUnit = "QUINTAL";
	private String notes;

	public Long getFieldId() { return fieldId; }
	public void setFieldId(Long fieldId) { this.fieldId = fieldId; }
	public Long getCropId() { return cropId; }
	public void setCropId(Long cropId) { this.cropId = cropId; }
	public String getSeason() { return season; }
	public void setSeason(String season) { this.season = season; }
	public LocalDate getSowingDate() { return sowingDate; }
	public void setSowingDate(LocalDate sowingDate) { this.sowingDate = sowingDate; }
	public String getSeedVariety() { return seedVariety; }
	public void setSeedVariety(String seedVariety) { this.seedVariety = seedVariety; }
	public BigDecimal getExpectedYieldQuintals() { return expectedYieldQuintals; }
	public void setExpectedYieldQuintals(BigDecimal expectedYieldQuintals) { this.expectedYieldQuintals = expectedYieldQuintals; }
	public String getNotes() { return notes; }
	public void setNotes(String notes) { this.notes = notes; }
	public LocalDate getExpectedHarvestDate() { return expectedHarvestDate; }
	public void setExpectedHarvestDate(LocalDate expectedHarvestDate) { this.expectedHarvestDate = expectedHarvestDate; }
	public BigDecimal getSeedQuantity() { return seedQuantity; }
	public void setSeedQuantity(BigDecimal seedQuantity) { this.seedQuantity = seedQuantity; }
	public String getSeedUnit() { return seedUnit; }
	public void setSeedUnit(String seedUnit) { this.seedUnit = seedUnit; }
	public String getYieldUnit() { return yieldUnit; }
	public void setYieldUnit(String yieldUnit) { this.yieldUnit = yieldUnit; }
}
