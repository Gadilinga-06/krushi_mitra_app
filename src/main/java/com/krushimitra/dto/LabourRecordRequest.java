package com.krushimitra.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class LabourRecordRequest {

	private Long farmId;

	@NotBlank(message = "Worker name is required")
	@Size(max = 150)
	private String workerName;

	@Size(max = 20)
	private String workerPhone;

	@NotBlank(message = "Work type is required")
	@Size(max = 100)
	private String workType;

	@NotNull(message = "Work date is required")
	private LocalDate workDate = LocalDate.now();

	@DecimalMin(value = "0.50", message = "Hours worked must be positive")
	private BigDecimal hoursWorked = new BigDecimal("8.00");

	@NotNull(message = "Wage amount is required")
	@DecimalMin(value = "1.00", message = "Wage amount must be greater than zero")
	private BigDecimal wageAmount;

	@Size(max = 30)
	private String paymentStatus = "PENDING";

	private LocalDate paidDate;

	@Size(max = 500)
	private String notes;

	public Long getFarmId() {
		return farmId;
	}

	public void setFarmId(Long farmId) {
		this.farmId = farmId;
	}

	public String getWorkerName() {
		return workerName;
	}

	public void setWorkerName(String workerName) {
		this.workerName = workerName;
	}

	public String getWorkerPhone() {
		return workerPhone;
	}

	public void setWorkerPhone(String workerPhone) {
		this.workerPhone = workerPhone;
	}

	public String getWorkType() {
		return workType;
	}

	public void setWorkType(String workType) {
		this.workType = workType;
	}

	public LocalDate getWorkDate() {
		return workDate;
	}

	public void setWorkDate(LocalDate workDate) {
		this.workDate = workDate;
	}

	public BigDecimal getHoursWorked() {
		return hoursWorked;
	}

	public void setHoursWorked(BigDecimal hoursWorked) {
		this.hoursWorked = hoursWorked;
	}

	public BigDecimal getWageAmount() {
		return wageAmount;
	}

	public void setWageAmount(BigDecimal wageAmount) {
		this.wageAmount = wageAmount;
	}

	public String getPaymentStatus() {
		return paymentStatus;
	}

	public void setPaymentStatus(String paymentStatus) {
		this.paymentStatus = paymentStatus;
	}

	public LocalDate getPaidDate() {
		return paidDate;
	}

	public void setPaidDate(LocalDate paidDate) {
		this.paidDate = paidDate;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}
}
