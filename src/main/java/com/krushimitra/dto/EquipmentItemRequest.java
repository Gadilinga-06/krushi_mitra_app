package com.krushimitra.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class EquipmentItemRequest {

	private Long farmId;

	@NotBlank(message = "Equipment name is required")
	@Size(max = 150)
	private String name;

	@NotBlank(message = "Equipment type is required")
	@Size(max = 80)
	private String equipmentType = "TRACTOR";

	private LocalDate purchaseDate;

	private LocalDate lastMaintenanceDate;

	private LocalDate nextMaintenanceDate;

	@Size(max = 40)
	private String conditionStatus = "GOOD";

	@Size(max = 500)
	private String maintenanceNotes;

	public Long getFarmId() {
		return farmId;
	}

	public void setFarmId(Long farmId) {
		this.farmId = farmId;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getEquipmentType() {
		return equipmentType;
	}

	public void setEquipmentType(String equipmentType) {
		this.equipmentType = equipmentType;
	}

	public LocalDate getPurchaseDate() {
		return purchaseDate;
	}

	public void setPurchaseDate(LocalDate purchaseDate) {
		this.purchaseDate = purchaseDate;
	}

	public LocalDate getLastMaintenanceDate() {
		return lastMaintenanceDate;
	}

	public void setLastMaintenanceDate(LocalDate lastMaintenanceDate) {
		this.lastMaintenanceDate = lastMaintenanceDate;
	}

	public LocalDate getNextMaintenanceDate() {
		return nextMaintenanceDate;
	}

	public void setNextMaintenanceDate(LocalDate nextMaintenanceDate) {
		this.nextMaintenanceDate = nextMaintenanceDate;
	}

	public String getConditionStatus() {
		return conditionStatus;
	}

	public void setConditionStatus(String conditionStatus) {
		this.conditionStatus = conditionStatus;
	}

	public String getMaintenanceNotes() {
		return maintenanceNotes;
	}

	public void setMaintenanceNotes(String maintenanceNotes) {
		this.maintenanceNotes = maintenanceNotes;
	}
}
