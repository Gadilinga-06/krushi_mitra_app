package com.krushimitra.dto;

import jakarta.validation.constraints.NotBlank;

public class DiseaseGuidanceRequest {

	@NotBlank(message = "Advisor guidance notes are required")
	private String advisorNotes;

	private String finalGuidance;
	private boolean requestAdditionalPhoto = false;

	public String getAdvisorNotes() { return advisorNotes; }
	public void setAdvisorNotes(String advisorNotes) { this.advisorNotes = advisorNotes; }
	public String getFinalGuidance() { return finalGuidance; }
	public void setFinalGuidance(String finalGuidance) { this.finalGuidance = finalGuidance; }
	public boolean isRequestAdditionalPhoto() { return requestAdditionalPhoto; }
	public void setRequestAdditionalPhoto(boolean requestAdditionalPhoto) { this.requestAdditionalPhoto = requestAdditionalPhoto; }
}
