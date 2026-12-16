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
@Table(name = "farmer_expenses")
public class FarmerExpense extends TenantAwareEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "farmer_id", nullable = false)
	private User farmer;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "farm_id")
	private Farm farm;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "field_id")
	private FarmField field;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "crop_cycle_id")
	private CropCycle cropCycle;

	@Column(name = "entry_type", nullable = false, length = 20)
	private String entryType = "EXPENSE";

	@Column(name = "category", nullable = false, length = 50)
	private String category;

	@Column(name = "amount", nullable = false, precision = 12, scale = 2)
	private BigDecimal amount;

	@Column(name = "transaction_date", nullable = false)
	private LocalDate transactionDate;

	@Column(name = "description", length = 500)
	private String description;

	@Column(name = "payment_mode", length = 40)
	private String paymentMode = "CASH";

	@Column(name = "quantity", precision = 12, scale = 2)
	private BigDecimal quantity;

	@Column(name = "unit", length = 30)
	private String unit;

	@Column(name = "unit_price", precision = 12, scale = 2)
	private BigDecimal unitPrice;

	@Column(name = "counterparty_name", length = 150)
	private String counterpartyName;

	@Column(name = "receipt_storage_key", length = 500)
	private String receiptStorageKey;

	@Column(name = "receipt_filename", length = 200)
	private String receiptFilename;

	@Column(name = "receipt_content_type", length = 100)
	private String receiptContentType;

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

	public CropCycle getCropCycle() {
		return cropCycle;
	}

	public void setCropCycle(CropCycle cropCycle) {
		this.cropCycle = cropCycle;
	}

	public String getEntryType() {
		return entryType;
	}

	public void setEntryType(String entryType) {
		this.entryType = entryType;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public void setAmount(BigDecimal amount) {
		this.amount = amount;
	}

	public LocalDate getTransactionDate() {
		return transactionDate;
	}

	public void setTransactionDate(LocalDate transactionDate) {
		this.transactionDate = transactionDate;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getPaymentMode() {
		return paymentMode;
	}

	public void setPaymentMode(String paymentMode) {
		this.paymentMode = paymentMode;
	}

	public FarmField getField() { return field; }
	public void setField(FarmField field) { this.field = field; }
	public BigDecimal getQuantity() { return quantity; }
	public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
	public String getUnit() { return unit; }
	public void setUnit(String unit) { this.unit = unit; }
	public BigDecimal getUnitPrice() { return unitPrice; }
	public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
	public String getCounterpartyName() { return counterpartyName; }
	public void setCounterpartyName(String counterpartyName) { this.counterpartyName = counterpartyName; }
	public String getReceiptStorageKey() { return receiptStorageKey; }
	public void setReceiptStorageKey(String receiptStorageKey) { this.receiptStorageKey = receiptStorageKey; }
	public String getReceiptFilename() { return receiptFilename; }
	public void setReceiptFilename(String receiptFilename) { this.receiptFilename = receiptFilename; }
	public String getReceiptContentType() { return receiptContentType; }
	public void setReceiptContentType(String receiptContentType) { this.receiptContentType = receiptContentType; }
}
