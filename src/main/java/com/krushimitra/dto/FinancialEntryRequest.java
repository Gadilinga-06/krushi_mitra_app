package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class FinancialEntryRequest {

	@NotBlank(message = "Entry type is required")
	private String entryType = "EXPENSE";

	@NotBlank(message = "Category is required")
	@Size(max = 50)
	private String category;

	@NotNull(message = "Amount is required")
	@DecimalMin(value = "1.00", message = "Amount must be at least 1.00")
	private BigDecimal amount;

	@NotNull(message = "Date is required")
	private LocalDate transactionDate;

	@Size(max = 500)
	private String description;

	private String paymentMode = "CASH";
	private Long farmId;

	public String getEntryType() { return entryType; }
	public void setEntryType(String entryType) { this.entryType = entryType; }
	public String getCategory() { return category; }
	public void setCategory(String category) { this.category = category; }
	public BigDecimal getAmount() { return amount; }
	public void setAmount(BigDecimal amount) { this.amount = amount; }
	public LocalDate getTransactionDate() { return transactionDate; }
	public void setTransactionDate(LocalDate transactionDate) { this.transactionDate = transactionDate; }
	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }
	public String getPaymentMode() { return paymentMode; }
	public void setPaymentMode(String paymentMode) { this.paymentMode = paymentMode; }
	public Long getFarmId() { return farmId; }
	public void setFarmId(Long farmId) { this.farmId = farmId; }
}
