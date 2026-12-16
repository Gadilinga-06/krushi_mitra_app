package com.krushimitra.entity;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "farmer_scheme_applications")
public class FarmerSchemeApplication extends TenantAwareEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "farmer_id", nullable = false)
	private User farmer;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "scheme_id", nullable = false)
	private GovernmentScheme scheme;

	@Column(name = "status", nullable = false, length = 40)
	private String status = "INTERESTED";

	@Column(name = "reference_number", length = 120)
	private String referenceNumber;

	@Column(name = "submission_date")
	private LocalDate submissionDate;

	@Column(name = "follow_up_date")
	private LocalDate followUpDate;

	@Column(name = "notes", columnDefinition = "TEXT")
	private String notes;

	@Column(name = "last_reminded_on")
	private LocalDate lastRemindedOn;

	public User getFarmer() { return farmer; }
	public void setFarmer(User farmer) { this.farmer = farmer; }
	public GovernmentScheme getScheme() { return scheme; }
	public void setScheme(GovernmentScheme scheme) { this.scheme = scheme; }
	public String getStatus() { return status; }
	public void setStatus(String status) { this.status = status; }
	public String getReferenceNumber() { return referenceNumber; }
	public void setReferenceNumber(String referenceNumber) { this.referenceNumber = referenceNumber; }
	public LocalDate getSubmissionDate() { return submissionDate; }
	public void setSubmissionDate(LocalDate submissionDate) { this.submissionDate = submissionDate; }
	public LocalDate getFollowUpDate() { return followUpDate; }
	public void setFollowUpDate(LocalDate followUpDate) { this.followUpDate = followUpDate; }
	public String getNotes() { return notes; }
	public void setNotes(String notes) { this.notes = notes; }
	public LocalDate getLastRemindedOn() { return lastRemindedOn; }
	public void setLastRemindedOn(LocalDate lastRemindedOn) { this.lastRemindedOn = lastRemindedOn; }
}
