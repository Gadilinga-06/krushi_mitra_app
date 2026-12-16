package com.krushimitra.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "crop_cycles")
public class CropCycle extends TenantAwareEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "farmer_id", nullable = false)
	private User farmer;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "field_id", nullable = false)
	private FarmField field;

	@ManyToOne(fetch = FetchType.EAGER, optional = false)
	@JoinColumn(name = "crop_id", nullable = false)
	private Crop crop;

	@Column(name = "season", nullable = false, length = 50)
	private String season;

	@Column(name = "sowing_date", nullable = false)
	private LocalDate sowingDate;

	@Column(name = "expected_harvest_date")
	private LocalDate expectedHarvestDate;

	@Column(name = "actual_harvest_date")
	private LocalDate actualHarvestDate;

	@Column(name = "seed_variety", length = 120)
	private String seedVariety;

	@Column(name = "seed_quantity", precision = 10, scale = 2)
	private BigDecimal seedQuantity;

	@Column(name = "seed_unit", nullable = false, length = 30)
	private String seedUnit = "KG";

	@Column(name = "expected_yield_quintals", precision = 10, scale = 2)
	private BigDecimal expectedYieldQuintals;

	@Column(name = "actual_yield_quintals", precision = 10, scale = 2)
	private BigDecimal actualYieldQuintals;

	@Column(name = "yield_unit", nullable = false, length = 30)
	private String yieldUnit = "QUINTAL";

	@Column(name = "status", nullable = false, length = 40)
	private String status = "GROWING";

	@Column(name = "notes", columnDefinition = "TEXT")
	private String notes;

	public User getFarmer() {
		return farmer;
	}

	public void setFarmer(User farmer) {
		this.farmer = farmer;
	}

	public FarmField getField() {
		return field;
	}

	public void setField(FarmField field) {
		this.field = field;
	}

	public Crop getCrop() {
		return crop;
	}

	public void setCrop(Crop crop) {
		this.crop = crop;
	}

	public String getSeason() {
		return season;
	}

	public void setSeason(String season) {
		this.season = season;
	}

	public LocalDate getSowingDate() {
		return sowingDate;
	}

	public void setSowingDate(LocalDate sowingDate) {
		this.sowingDate = sowingDate;
	}

	public LocalDate getExpectedHarvestDate() {
		return expectedHarvestDate;
	}

	public void setExpectedHarvestDate(LocalDate expectedHarvestDate) {
		this.expectedHarvestDate = expectedHarvestDate;
	}

	public LocalDate getActualHarvestDate() {
		return actualHarvestDate;
	}

	public void setActualHarvestDate(LocalDate actualHarvestDate) {
		this.actualHarvestDate = actualHarvestDate;
	}

	public String getSeedVariety() {
		return seedVariety;
	}

	public void setSeedVariety(String seedVariety) {
		this.seedVariety = seedVariety;
	}

	public BigDecimal getExpectedYieldQuintals() {
		return expectedYieldQuintals;
	}

	public void setExpectedYieldQuintals(BigDecimal expectedYieldQuintals) {
		this.expectedYieldQuintals = expectedYieldQuintals;
	}

	public BigDecimal getActualYieldQuintals() {
		return actualYieldQuintals;
	}

	public void setActualYieldQuintals(BigDecimal actualYieldQuintals) {
		this.actualYieldQuintals = actualYieldQuintals;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public BigDecimal getSeedQuantity() {
		return seedQuantity;
	}

	public void setSeedQuantity(BigDecimal seedQuantity) {
		this.seedQuantity = seedQuantity;
	}

	public String getSeedUnit() {
		return seedUnit;
	}

	public void setSeedUnit(String seedUnit) {
		this.seedUnit = seedUnit;
	}

	public String getYieldUnit() {
		return yieldUnit;
	}

	public void setYieldUnit(String yieldUnit) {
		this.yieldUnit = yieldUnit;
	}
}
