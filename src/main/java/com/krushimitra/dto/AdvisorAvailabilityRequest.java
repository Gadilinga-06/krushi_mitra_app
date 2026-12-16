package com.krushimitra.dto;

import jakarta.validation.constraints.Size;

public class AdvisorAvailabilityRequest {

	private boolean availableForConsultation = true;

	@Size(max = 255)
	private String availabilityNote;

	public boolean isAvailableForConsultation() { return availableForConsultation; }
	public void setAvailableForConsultation(boolean availableForConsultation) { this.availableForConsultation = availableForConsultation; }
	public String getAvailabilityNote() { return availabilityNote; }
	public void setAvailabilityNote(String availabilityNote) { this.availabilityNote = availabilityNote; }
}
