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
 * Farm worker wage and daily labour tracking record scoped to tenant and farmer.
 */
@Entity
@Table(name = "labour_records")
public class LabourRecord extends TenantAwareEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "farmer_id", nullable = false)
	private User farmer;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "farm_id")
	private Farm farm;

	@Column(name = "worker_name", nullable = false, length = 150)
	private String workerName;

	@Column(name = "worker_phone", length = 20)
	private String workerPhone;

	@Column(name = "work_type", nullable = false, length = 100)
	private String workType;

	@Column(name = "work_date", nullable = false)
	private LocalDate workDate;

	@Column(name = "hours_worked", precision = 5, scale = 2)
	private BigDecimal hoursWorked = new BigDecimal("8.00");

	@Column(name = "wage_amount", nullable = false, precision = 10, scale = 2)
	private BigDecimal wageAmount;

	@Column(name = "payment_status", nullable = false, length = 30)
	private String paymentStatus = "PENDING";

	@Column(name = "paid_date")
	private LocalDate paidDate;

	@Column(name = "notes", length = 500)
	private String notes;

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
