package com.krushimitra.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Farm agricultural input stock record (seeds, fertilizers, pesticides, feed).
 */
@Entity
@Table(name = "inventory")
public class InventoryItem extends TenantAwareEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "farmer_id", nullable = false)
	private User farmer;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "farm_id")
	private Farm farm;

	@Column(name = "item_name", nullable = false, length = 150)
	private String itemName;

	@Column(name = "category", nullable = false, length = 40)
	private String category;

	@Column(name = "quantity", nullable = false, precision = 12, scale = 2)
	private BigDecimal quantity = BigDecimal.ZERO;

	@Column(name = "unit", nullable = false, length = 30)
	private String unit;

	@Column(name = "reorder_threshold", nullable = false, precision = 12, scale = 2)
	private BigDecimal reorderThreshold = BigDecimal.ZERO;

	@Column(name = "unit_cost", precision = 10, scale = 2)
	private BigDecimal unitCost;

	@Column(name = "expiry_date")
	private LocalDate expiryDate;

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

	public String getItemName() {
		return itemName;
	}

	public void setItemName(String itemName) {
		this.itemName = itemName;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public BigDecimal getQuantity() {
		return quantity;
	}

	public void setQuantity(BigDecimal quantity) {
		this.quantity = quantity;
	}

	public String getUnit() {
		return unit;
	}

	public void setUnit(String unit) {
		this.unit = unit;
	}

	public BigDecimal getReorderThreshold() {
		return reorderThreshold;
	}

	public void setReorderThreshold(BigDecimal reorderThreshold) {
		this.reorderThreshold = reorderThreshold;
	}

	public BigDecimal getUnitCost() {
		return unitCost;
	}

	public void setUnitCost(BigDecimal unitCost) {
		this.unitCost = unitCost;
	}

	public LocalDate getExpiryDate() {
		return expiryDate;
	}

	public void setExpiryDate(LocalDate expiryDate) {
		this.expiryDate = expiryDate;
	}
}
