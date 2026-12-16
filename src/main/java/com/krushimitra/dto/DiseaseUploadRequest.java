package com.krushimitra.dto;

import jakarta.validation.constraints.Size;

public class DiseaseUploadRequest {

	private Long cropId;
	private Long farmId;
	private Long fieldId;

	@Size(max = 1500, message = "Symptoms description cannot exceed 1500 characters")
	private String symptomsNotes;

	private boolean requestAdvisorReview = false;

	public Long getCropId() { return cropId; }
	public void setCropId(Long cropId) { this.cropId = cropId; }
	public Long getFarmId() { return farmId; }
	public void setFarmId(Long farmId) { this.farmId = farmId; }
	public Long getFieldId() { return fieldId; }
	public void setFieldId(Long fieldId) { this.fieldId = fieldId; }
	public String getSymptomsNotes() { return symptomsNotes; }
	public void setSymptomsNotes(String symptomsNotes) { this.symptomsNotes = symptomsNotes; }
	public boolean isRequestAdvisorReview() { return requestAdvisorReview; }
	public void setRequestAdvisorReview(boolean requestAdvisorReview) { this.requestAdvisorReview = requestAdvisorReview; }
}
