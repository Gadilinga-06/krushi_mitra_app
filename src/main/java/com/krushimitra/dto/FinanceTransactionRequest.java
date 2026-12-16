package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class FinanceTransactionRequest {

	@NotBlank(message = "Entry type is required")
	private String entryType = "EXPENSE";

	@NotBlank(message = "Category is required")
	@Size(max = 50)
	private String category;

	@NotNull(message = "Amount is required")
	@DecimalMin(value = "0.01", message = "Amount must be greater than zero")
	private BigDecimal amount;

	@NotNull(message = "Transaction date is required")
	private LocalDate transactionDate;

	private Long farmId;
	private Long fieldId;
	private Long cropCycleId;

	@Size(max = 500, message = "Description cannot exceed 500 characters")
	private String description;

	@Size(max = 40)
	private String paymentMode = "CASH";

	@DecimalMin(value = "0.01", message = "Quantity must be greater than zero")
	private BigDecimal quantity;

	@Size(max = 30)
	private String unit;

	@DecimalMin(value = "0.01", message = "Selling price per unit must be greater than zero")
	private BigDecimal unitPrice;

	@Size(max = 150)
	private String counterpartyName;

	public String getEntryType() { return entryType; }
	public void setEntryType(String entryType) { this.entryType = entryType; }
	public String getCategory() { return category; }
	public void setCategory(String category) { this.category = category; }
	public BigDecimal getAmount() { return amount; }
	public void setAmount(BigDecimal amount) { this.amount = amount; }
	public LocalDate getTransactionDate() { return transactionDate; }
	public void setTransactionDate(LocalDate transactionDate) { this.transactionDate = transactionDate; }
	public Long getFarmId() { return farmId; }
	public void setFarmId(Long farmId) { this.farmId = farmId; }
	public Long getFieldId() { return fieldId; }
	public void setFieldId(Long fieldId) { this.fieldId = fieldId; }
	public Long getCropCycleId() { return cropCycleId; }
	public void setCropCycleId(Long cropCycleId) { this.cropCycleId = cropCycleId; }
	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }
	public String getPaymentMode() { return paymentMode; }
	public void setPaymentMode(String paymentMode) { this.paymentMode = paymentMode; }
	public BigDecimal getQuantity() { return quantity; }
	public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
	public String getUnit() { return unit; }
	public void setUnit(String unit) { this.unit = unit; }
	public BigDecimal getUnitPrice() { return unitPrice; }
	public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
	public String getCounterpartyName() { return counterpartyName; }
	public void setCounterpartyName(String counterpartyName) { this.counterpartyName = counterpartyName; }
}
