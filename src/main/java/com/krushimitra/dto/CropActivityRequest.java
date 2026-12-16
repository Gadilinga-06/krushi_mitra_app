package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CropActivityRequest {

	@NotBlank(message = "Activity type is required")
	@Size(max = 60)
	private String activityType;

	@NotBlank(message = "Title is required")
	@Size(max = 150)
	private String title;

	private String description;

	@NotNull(message = "Activity date is required")
	private LocalDate scheduledDate;

	@DecimalMin(value = "0.0", message = "Quantity cannot be negative")
	private BigDecimal quantity;

	@Size(max = 30)
	private String quantityUnit;

	@DecimalMin(value = "0.0", message = "Cost cannot be negative")
	private BigDecimal cost;

	private String notes;
	private boolean reminderEnabled = true;

	public String getActivityType() { return activityType; }
	public void setActivityType(String activityType) { this.activityType = activityType; }
	public String getTitle() { return title; }
	public void setTitle(String title) { this.title = title; }
	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }
	public LocalDate getScheduledDate() { return scheduledDate; }
	public void setScheduledDate(LocalDate scheduledDate) { this.scheduledDate = scheduledDate; }
	public BigDecimal getQuantity() { return quantity; }
	public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
	public String getQuantityUnit() { return quantityUnit; }
	public void setQuantityUnit(String quantityUnit) { this.quantityUnit = quantityUnit; }
	public BigDecimal getCost() { return cost; }
	public void setCost(BigDecimal cost) { this.cost = cost; }
	public String getNotes() { return notes; }
	public void setNotes(String notes) { this.notes = notes; }
	public boolean isReminderEnabled() { return reminderEnabled; }
	public void setReminderEnabled(boolean reminderEnabled) { this.reminderEnabled = reminderEnabled; }
}
