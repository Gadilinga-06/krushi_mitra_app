package com.krushimitra.entity;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "disease_records")
public class DiseaseRecord extends TenantAwareEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "farmer_id", nullable = false)
	private User farmer;

	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "crop_id")
	private Crop crop;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "farm_id")
	private Farm farm;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "field_id")
	private FarmField field;

	@Column(name = "image_path", nullable = false, length = 500)
	private String imagePath;

	@Column(name = "symptoms_notes", columnDefinition = "TEXT")
	private String symptomsNotes;

	@Column(name = "detected_crop_name", length = 120)
	private String detectedCropName;

	@Column(name = "predicted_condition", length = 180)
	private String predictedCondition;

	@Column(name = "predicted_condition_kn", length = 180)
	private String predictedConditionKn;

	@Column(name = "confidence_score", precision = 5, scale = 2)
	private BigDecimal confidenceScore;

	@Column(name = "diagnoses_json", columnDefinition = "TEXT")
	private String diagnosesJson;

	@Column(name = "healthy_probability", precision = 5, scale = 2)
	private BigDecimal healthyProbability;

	@Column(name = "image_quality_status", nullable = false, length = 30)
	private String imageQualityStatus = "OK";

	@Column(name = "possible_causes", columnDefinition = "TEXT")
	private String possibleCauses;

	@Column(name = "preventive_measures", columnDefinition = "TEXT")
	private String preventiveMeasures;

	@Column(name = "expert_consultation_recommended", nullable = false)
	private boolean expertConsultationRecommended = true;

	@Column(name = "disclaimer_text", nullable = false, length = 500)
	private String disclaimerText;

	@Column(name = "ai_provider", length = 80)
	private String aiProvider;

	@Column(name = "ai_model_version", length = 80)
	private String aiModelVersion;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "reviewed_by_advisor_id")
	private User reviewedByAdvisor;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "assigned_advisor_id")
	private User assignedAdvisor;

	@Column(name = "advisor_notes", columnDefinition = "TEXT")
	private String advisorNotes;

	@Column(name = "final_guidance", columnDefinition = "TEXT")
	private String finalGuidance;

	@Column(name = "advisor_review_requested", nullable = false)
	private boolean advisorReviewRequested = false;

	@Column(name = "additional_photo_requested", nullable = false)
	private boolean additionalPhotoRequested = false;

	@Column(name = "reviewed_at")
	private Instant reviewedAt;

	@Column(name = "status", nullable = false, length = 40)
	private String status = "ANALYZED";

	public User getFarmer() {
		return farmer;
	}

	public void setFarmer(User farmer) {
		this.farmer = farmer;
	}

	public Crop getCrop() {
		return crop;
	}

	public void setCrop(Crop crop) {
		this.crop = crop;
	}

	public String getImagePath() {
		return imagePath;
	}

	public void setImagePath(String imagePath) {
		this.imagePath = imagePath;
	}

	public String getSymptomsNotes() {
		return symptomsNotes;
	}

	public void setSymptomsNotes(String symptomsNotes) {
		this.symptomsNotes = symptomsNotes;
	}

	public String getPredictedCondition() {
		return predictedCondition;
	}

	public void setPredictedCondition(String predictedCondition) {
		this.predictedCondition = predictedCondition;
	}

	public BigDecimal getConfidenceScore() {
		return confidenceScore;
	}

	public void setConfidenceScore(BigDecimal confidenceScore) {
		this.confidenceScore = confidenceScore;
	}

	public String getPossibleCauses() {
		return possibleCauses;
	}

	public void setPossibleCauses(String possibleCauses) {
		this.possibleCauses = possibleCauses;
	}

	public String getPreventiveMeasures() {
		return preventiveMeasures;
	}

	public void setPreventiveMeasures(String preventiveMeasures) {
		this.preventiveMeasures = preventiveMeasures;
	}

	public boolean isExpertConsultationRecommended() {
		return expertConsultationRecommended;
	}

	public void setExpertConsultationRecommended(boolean expertConsultationRecommended) {
		this.expertConsultationRecommended = expertConsultationRecommended;
	}

	public String getDisclaimerText() {
		return disclaimerText;
	}

	public void setDisclaimerText(String disclaimerText) {
		this.disclaimerText = disclaimerText;
	}

	public String getAiProvider() {
		return aiProvider;
	}

	public void setAiProvider(String aiProvider) {
		this.aiProvider = aiProvider;
	}

	public User getReviewedByAdvisor() {
		return reviewedByAdvisor;
	}

	public void setReviewedByAdvisor(User reviewedByAdvisor) {
		this.reviewedByAdvisor = reviewedByAdvisor;
	}

	public String getAdvisorNotes() {
		return advisorNotes;
	}

	public void setAdvisorNotes(String advisorNotes) {
		this.advisorNotes = advisorNotes;
	}

	public String getStatus() {
		return status;
	}

	public void setStatus(String status) {
		this.status = status;
	}

	public Farm getFarm() { return farm; }
	public void setFarm(Farm farm) { this.farm = farm; }
	public FarmField getField() { return field; }
	public void setField(FarmField field) { this.field = field; }
	public String getDetectedCropName() { return detectedCropName; }
	public void setDetectedCropName(String detectedCropName) { this.detectedCropName = detectedCropName; }
	public String getPredictedConditionKn() { return predictedConditionKn; }
	public void setPredictedConditionKn(String predictedConditionKn) { this.predictedConditionKn = predictedConditionKn; }
	public String getDiagnosesJson() { return diagnosesJson; }
	public void setDiagnosesJson(String diagnosesJson) { this.diagnosesJson = diagnosesJson; }
	public BigDecimal getHealthyProbability() { return healthyProbability; }
	public void setHealthyProbability(BigDecimal healthyProbability) { this.healthyProbability = healthyProbability; }
	public String getImageQualityStatus() { return imageQualityStatus; }
	public void setImageQualityStatus(String imageQualityStatus) { this.imageQualityStatus = imageQualityStatus; }
	public String getAiModelVersion() { return aiModelVersion; }
	public void setAiModelVersion(String aiModelVersion) { this.aiModelVersion = aiModelVersion; }
	public User getAssignedAdvisor() { return assignedAdvisor; }
	public void setAssignedAdvisor(User assignedAdvisor) { this.assignedAdvisor = assignedAdvisor; }
	public String getFinalGuidance() { return finalGuidance; }
	public void setFinalGuidance(String finalGuidance) { this.finalGuidance = finalGuidance; }
	public boolean isAdvisorReviewRequested() { return advisorReviewRequested; }
	public void setAdvisorReviewRequested(boolean advisorReviewRequested) { this.advisorReviewRequested = advisorReviewRequested; }
	public boolean isAdditionalPhotoRequested() { return additionalPhotoRequested; }
	public void setAdditionalPhotoRequested(boolean additionalPhotoRequested) { this.additionalPhotoRequested = additionalPhotoRequested; }
	public Instant getReviewedAt() { return reviewedAt; }
	public void setReviewedAt(Instant reviewedAt) { this.reviewedAt = reviewedAt; }
}
