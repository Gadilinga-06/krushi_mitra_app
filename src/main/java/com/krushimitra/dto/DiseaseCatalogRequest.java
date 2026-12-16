package com.krushimitra.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class DiseaseCatalogRequest {

	@NotBlank(message = "Disease code is required")
	@Size(max = 80)
	private String diseaseCode;

	private Long cropId;

	@NotBlank(message = "English disease name is required")
	@Size(max = 180)
	private String nameEn;

	@Size(max = 180)
	private String nameKn;

	@NotBlank(message = "Symptoms description is required")
	private String symptoms;

	@NotBlank(message = "Preventive measures are required")
	private String preventiveMeasures;

	@NotBlank(message = "Crop management guidance is required")
	private String cropManagementGuidance;

	@NotBlank(message = "Treatment guidance is required")
	private String treatmentGuidance;

	@NotBlank(message = "Safety precautions are required")
	private String safetyPrecautions;

	@NotBlank(message = "Reference source is required")
	@Size(max = 250)
	private String referenceSource;

	public String getDiseaseCode() { return diseaseCode; }
	public void setDiseaseCode(String diseaseCode) { this.diseaseCode = diseaseCode; }
	public Long getCropId() { return cropId; }
	public void setCropId(Long cropId) { this.cropId = cropId; }
	public String getNameEn() { return nameEn; }
	public void setNameEn(String nameEn) { this.nameEn = nameEn; }
	public String getNameKn() { return nameKn; }
	public void setNameKn(String nameKn) { this.nameKn = nameKn; }
	public String getSymptoms() { return symptoms; }
	public void setSymptoms(String symptoms) { this.symptoms = symptoms; }
	public String getPreventiveMeasures() { return preventiveMeasures; }
	public void setPreventiveMeasures(String preventiveMeasures) { this.preventiveMeasures = preventiveMeasures; }
	public String getCropManagementGuidance() { return cropManagementGuidance; }
	public void setCropManagementGuidance(String cropManagementGuidance) { this.cropManagementGuidance = cropManagementGuidance; }
	public String getTreatmentGuidance() { return treatmentGuidance; }
	public void setTreatmentGuidance(String treatmentGuidance) { this.treatmentGuidance = treatmentGuidance; }
	public String getSafetyPrecautions() { return safetyPrecautions; }
	public void setSafetyPrecautions(String safetyPrecautions) { this.safetyPrecautions = safetyPrecautions; }
	public String getReferenceSource() { return referenceSource; }
	public void setReferenceSource(String referenceSource) { this.referenceSource = referenceSource; }
}
