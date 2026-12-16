package com.krushimitra.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Editable advisor profile payload for MVC forms and REST API updates.
 */
public class AdvisorProfileUpdateRequest {

	@NotBlank(message = "Full name is required")
	@Size(min = 2, max = 150, message = "Full name must be between 2 and 150 characters")
	private String fullName;

	@Pattern(
			regexp = "^$|^(\\+91|91|0)?[\\s\\-]?[6-9]\\d{9}$",
			message = "Enter a valid 10-digit Indian mobile number"
	)
	private String mobileNumber;

	@Size(max = 16)
	private String preferredLanguage = "kn";

	@NotBlank(message = "Qualification is required")
	@Size(max = 150)
	private String qualification;

	@NotBlank(message = "Specialization is required")
	@Size(max = 150)
	private String specialization;

	@Min(value = 0, message = "Experience years cannot be negative")
	@Max(value = 80, message = "Experience years seems too large")
	private int experienceYears = 0;

	@Size(max = 80)
	private String registrationNumber;

	@Size(max = 120)
	private String district;

	@NotBlank(message = "State is required")
	@Size(max = 80)
	private String state = "Karnataka";

	@Size(max = 200)
	private String languagesSpoken = "Kannada,English";

	@Size(max = 2000)
	private String bio;

	private boolean availableForConsultation = true;

	@Size(max = 255)
	private String availabilityNote;

	public String getFullName() { return fullName; }
	public void setFullName(String fullName) { this.fullName = fullName; }
	public String getMobileNumber() { return mobileNumber; }
	public void setMobileNumber(String mobileNumber) { this.mobileNumber = mobileNumber; }
	public String getPreferredLanguage() { return preferredLanguage; }
	public void setPreferredLanguage(String preferredLanguage) { this.preferredLanguage = preferredLanguage; }
	public String getQualification() { return qualification; }
	public void setQualification(String qualification) { this.qualification = qualification; }
	public String getSpecialization() { return specialization; }
	public void setSpecialization(String specialization) { this.specialization = specialization; }
	public int getExperienceYears() { return experienceYears; }
	public void setExperienceYears(int experienceYears) { this.experienceYears = experienceYears; }
	public String getRegistrationNumber() { return registrationNumber; }
	public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }
	public String getDistrict() { return district; }
	public void setDistrict(String district) { this.district = district; }
	public String getState() { return state; }
	public void setState(String state) { this.state = state; }
	public String getLanguagesSpoken() { return languagesSpoken; }
	public void setLanguagesSpoken(String languagesSpoken) { this.languagesSpoken = languagesSpoken; }
	public String getBio() { return bio; }
	public void setBio(String bio) { this.bio = bio; }
	public boolean isAvailableForConsultation() { return availableForConsultation; }
	public void setAvailableForConsultation(boolean availableForConsultation) { this.availableForConsultation = availableForConsultation; }
	public String getAvailabilityNote() { return availabilityNote; }
	public void setAvailabilityNote(String availabilityNote) { this.availabilityNote = availabilityNote; }
}
