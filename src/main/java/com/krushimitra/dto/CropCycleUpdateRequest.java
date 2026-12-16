package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;

public class CropCycleUpdateRequest {

	private LocalDate expectedHarvestDate;
	private LocalDate actualHarvestDate;
	private BigDecimal actualYieldQuintals;
	private String yieldUnit = "QUINTAL";

	@NotBlank(message = "Status is required")
	private String status = "GROWING";

	private String notes;

	public LocalDate getExpectedHarvestDate() { return expectedHarvestDate; }
	public void setExpectedHarvestDate(LocalDate expectedHarvestDate) { this.expectedHarvestDate = expectedHarvestDate; }
	public LocalDate getActualHarvestDate() { return actualHarvestDate; }
	public void setActualHarvestDate(LocalDate actualHarvestDate) { this.actualHarvestDate = actualHarvestDate; }
	public BigDecimal getActualYieldQuintals() { return actualYieldQuintals; }
	public void setActualYieldQuintals(BigDecimal actualYieldQuintals) { this.actualYieldQuintals = actualYieldQuintals; }
	public String getYieldUnit() { return yieldUnit; }
	public void setYieldUnit(String yieldUnit) { this.yieldUnit = yieldUnit; }
	public String getStatus() { return status; }
	public void setStatus(String status) { this.status = status; }
	public String getNotes() { return notes; }
	public void setNotes(String notes) { this.notes = notes; }
}
