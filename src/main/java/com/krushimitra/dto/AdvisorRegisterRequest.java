package com.krushimitra.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class AdvisorRegisterRequest {

	@NotBlank(message = "Full name is required")
	@Size(min = 2, max = 150)
	private String fullName;

	@NotBlank(message = "Email is required")
	@Email(message = "Please enter a valid email address")
	private String email;

	@Pattern(
			regexp = "^(\\s*|(\\+91|91|0)?[\\s\\-]?[6-9]\\d{9})$",
			message = "Enter a valid 10-digit Indian mobile number"
	)
	private String mobileNumber;

	@NotBlank(message = "Password is required")
	@Size(min = 8, max = 72, message = "Password must be at least 8 characters")
	@Pattern(
			regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&#^()_+=-]).{8,}$",
			message = "Password must include uppercase, lowercase, number, and special character"
	)
	private String password;

	@NotBlank(message = "Please confirm your password")
	private String confirmPassword;

	@NotBlank(message = "Qualification is required")
	@Size(max = 150)
	private String qualification;

	@NotBlank(message = "Specialization is required")
	@Size(max = 150)
	private String specialization;

	@Min(0)
	@Max(70)
	private int experienceYears;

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

	private String tenantCode;

	public String getFullName() {
		return fullName;
	}

	public void setFullName(String fullName) {
		this.fullName = fullName;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getMobileNumber() {
		return mobileNumber;
	}

	public void setMobileNumber(String mobileNumber) {
		this.mobileNumber = mobileNumber;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public String getConfirmPassword() {
		return confirmPassword;
	}

	public void setConfirmPassword(String confirmPassword) {
		this.confirmPassword = confirmPassword;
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

	public String getTenantCode() {
		return tenantCode;
	}

	public void setTenantCode(String tenantCode) {
		this.tenantCode = tenantCode;
	}
}
