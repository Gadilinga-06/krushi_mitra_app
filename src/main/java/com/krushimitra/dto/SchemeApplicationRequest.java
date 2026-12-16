package com.krushimitra.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SchemeApplicationRequest {

	@NotBlank(message = "Application status is required")
	@Size(max = 40)
	private String status = "INTERESTED";

	@Size(max = 120, message = "Reference number cannot exceed 120 characters")
	private String referenceNumber;

	private LocalDate submissionDate;
	private LocalDate followUpDate;

	@Size(max = 2000, message = "Notes cannot exceed 2000 characters")
	private String notes;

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
}
