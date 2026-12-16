package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class InventoryItemRequest {

	private Long farmId;

	@NotBlank(message = "Item name is required")
	@Size(max = 150)
	private String itemName;

	@NotBlank(message = "Category is required")
	@Size(max = 40)
	private String category = "SEEDS";

	@NotNull(message = "Quantity is required")
	@DecimalMin(value = "0.00", message = "Quantity cannot be negative")
	private BigDecimal quantity = BigDecimal.ZERO;

	@NotBlank(message = "Unit is required")
	@Size(max = 30)
	private String unit = "Kg";

	@DecimalMin(value = "0.00", message = "Reorder threshold cannot be negative")
	private BigDecimal reorderThreshold = BigDecimal.ZERO;

	@DecimalMin(value = "0.00", message = "Unit cost cannot be negative")
	private BigDecimal unitCost;

	private LocalDate expiryDate;

	public Long getFarmId() {
		return farmId;
	}

	public void setFarmId(Long farmId) {
		this.farmId = farmId;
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
