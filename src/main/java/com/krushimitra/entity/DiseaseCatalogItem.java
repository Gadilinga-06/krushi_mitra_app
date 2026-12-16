package com.krushimitra.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "disease_catalogue")
public class DiseaseCatalogItem extends BaseEntity {

	@Column(name = "tenant_id")
	private Long tenantId;

	@Column(name = "disease_code", nullable = false, unique = true, length = 80)
	private String diseaseCode;

	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "crop_id")
	private Crop crop;

	@Column(name = "name_en", nullable = false, length = 180)
	private String nameEn;

	@Column(name = "name_kn", length = 180)
	private String nameKn;

	@Column(name = "symptoms", nullable = false, columnDefinition = "TEXT")
	private String symptoms;

	@Column(name = "preventive_measures", nullable = false, columnDefinition = "TEXT")
	private String preventiveMeasures;

	@Column(name = "crop_management_guidance", nullable = false, columnDefinition = "TEXT")
	private String cropManagementGuidance;

	@Column(name = "treatment_guidance", nullable = false, columnDefinition = "TEXT")
	private String treatmentGuidance;

	@Column(name = "safety_precautions", nullable = false, columnDefinition = "TEXT")
	private String safetyPrecautions;

	@Column(name = "reference_source", nullable = false, length = 250)
	private String referenceSource;

	@Column(name = "active", nullable = false)
	private boolean active = true;

	public Long getTenantId() { return tenantId; }
	public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
	public String getDiseaseCode() { return diseaseCode; }
	public void setDiseaseCode(String diseaseCode) { this.diseaseCode = diseaseCode; }
	public Crop getCrop() { return crop; }
	public void setCrop(Crop crop) { this.crop = crop; }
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
	public boolean isActive() { return active; }
	public void setActive(boolean active) { this.active = active; }
}
