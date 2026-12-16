package com.krushimitra.entity;

import java.time.Instant;

import com.krushimitra.constants.ApprovalStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/**
 * Agricultural advisor profile with admin approval metadata.
 */
@Entity
@Table(name = "advisor_profiles")
public class AdvisorProfile extends TenantAwareEntity {

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false, unique = true)
	private User user;

	@Column(name = "qualification", nullable = false, length = 150)
	private String qualification;

	@Column(name = "specialization", nullable = false, length = 150)
	private String specialization;

	@Column(name = "experience_years", nullable = false)
	private int experienceYears = 0;

	@Column(name = "registration_number", length = 80)
	private String registrationNumber;

	@Column(name = "district", length = 120)
	private String district;

	@Column(name = "state", nullable = false, length = 80)
	private String state = "Karnataka";

	@Column(name = "languages_spoken", length = 200)
	private String languagesSpoken = "Kannada,English";

	@Column(name = "bio", columnDefinition = "TEXT")
	private String bio;

	@Enumerated(EnumType.STRING)
	@Column(name = "approval_status", nullable = false, length = 30)
	private ApprovalStatus approvalStatus = ApprovalStatus.PENDING;

	@Column(name = "available_for_consultation", nullable = false)
	private boolean availableForConsultation = true;

	@Column(name = "availability_note", length = 255)
	private String availabilityNote;

	@Column(name = "approved_by_user_id")
	private Long approvedByUserId;

	@Column(name = "approved_at")
	private Instant approvedAt;

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}

	public String getQualification() {
		return qualification;
	}

	public void setQualification(String qualification) {
		this.qualification = qualification;
	}

	public String getSpecialization() {
		return specialization;
	}

	public void setSpecialization(String specialization) {
		this.specialization = specialization;
	}

	public int getExperienceYears() {
		return experienceYears;
	}

	public void setExperienceYears(int experienceYears) {
		this.experienceYears = experienceYears;
	}

	public String getRegistrationNumber() {
		return registrationNumber;
	}

	public void setRegistrationNumber(String registrationNumber) {
		this.registrationNumber = registrationNumber;
	}

	public String getDistrict() {
		return district;
	}

	public void setDistrict(String district) {
		this.district = district;
	}

	public String getState() {
		return state;
	}

	public void setState(String state) {
		this.state = state;
	}

	public String getLanguagesSpoken() {
		return languagesSpoken;
	}

	public void setLanguagesSpoken(String languagesSpoken) {
		this.languagesSpoken = languagesSpoken;
	}

	public String getBio() {
		return bio;
	}

	public void setBio(String bio) {
		this.bio = bio;
	}

	public ApprovalStatus getApprovalStatus() {
		return approvalStatus;
	}

	public void setApprovalStatus(ApprovalStatus approvalStatus) {
		this.approvalStatus = approvalStatus;
	}

	public boolean isAvailableForConsultation() {
		return availableForConsultation;
	}

	public void setAvailableForConsultation(boolean availableForConsultation) {
		this.availableForConsultation = availableForConsultation;
	}

	public String getAvailabilityNote() {
		return availabilityNote;
	}

	public void setAvailabilityNote(String availabilityNote) {
		this.availabilityNote = availabilityNote;
	}

	public Long getApprovedByUserId() {
		return approvedByUserId;
	}

	public void setApprovedByUserId(Long approvedByUserId) {
		this.approvedByUserId = approvedByUserId;
	}

	public Instant getApprovedAt() {
		return approvedAt;
	}

	public void setApprovedAt(Instant approvedAt) {
		this.approvedAt = approvedAt;
	}
}
