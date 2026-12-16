package com.krushimitra.entity;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Farm machinery and equipment asset with maintenance schedule tracking.
 */
@Entity
@Table(name = "equipment")
public class EquipmentItem extends TenantAwareEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "farmer_id", nullable = false)
	private User farmer;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "farm_id")
	private Farm farm;

	@Column(name = "name", nullable = false, length = 150)
	private String name;

	@Column(name = "equipment_type", nullable = false, length = 80)
	private String equipmentType;

	@Column(name = "purchase_date")
	private LocalDate purchaseDate;

	@Column(name = "last_maintenance_date")
	private LocalDate lastMaintenanceDate;

	@Column(name = "next_maintenance_date")
	private LocalDate nextMaintenanceDate;

	@Column(name = "condition_status", nullable = false, length = 40)
	private String conditionStatus = "GOOD";

	@Column(name = "maintenance_notes", length = 500)
	private String maintenanceNotes;

	public User getFarmer() {
		return farmer;
	}

	public void setFarmer(User farmer) {
		this.farmer = farmer;
	}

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
