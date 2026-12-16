package com.krushimitra.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class FarmerRegisterRequest {

	@NotBlank(message = "Full name is required")
	@Size(min = 2, max = 150, message = "Full name must be between 2 and 150 characters")
	private String fullName;

	@NotBlank(message = "Mobile number is required")
	@Pattern(regexp = "^(\\+91|91|0)?[\\s\\-]?[6-9]\\d{9}$", message = "Enter a valid 10-digit Indian mobile number")
	private String mobileNumber;

	@Email(message = "Please enter a valid email address")
	@Size(max = 150)
	private String email;

	@NotBlank(message = "Password is required")
	@Size(min = 8, max = 72, message = "Password must be at least 8 characters")
	@Pattern(
			regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&#^()_+=-]).{8,}$",
			message = "Password must include uppercase, lowercase, number, and special character"
	)
	private String password;

	@NotBlank(message = "Please confirm your password")
	@Size(max = 72)
	private String confirmPassword;

	@AssertTrue(message = "Please accept the Terms of Service and Privacy Policy")
	private boolean acceptTerms;

	@Size(max = 120)
	private String village;

	@Size(max = 120)
	private String taluk;

	@NotBlank(message = "District is required")
	@Size(max = 120)
	private String district;

	@NotBlank(message = "State is required")
	@Size(max = 80)
	private String state = "Karnataka";

	@Pattern(regexp = "^(\\d{6})?$", message = "Pincode must be 6 digits")
	private String pincode;

	private String preferredLanguage = "kn";

	private String tenantCode;

	public String getFullName() {
		return fullName;
	}

	public void setFullName(String fullName) {
		this.fullName = fullName;
	}

	public String getMobileNumber() {
		return mobileNumber;
	}

	public void setMobileNumber(String mobileNumber) {
		this.mobileNumber = mobileNumber;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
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

	public String getVillage() {
		return village;
	}

	public void setVillage(String village) {
		this.village = village;
	}

	public String getTaluk() {
		return taluk;
	}

	public void setTaluk(String taluk) {
		this.taluk = taluk;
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

	public String getPincode() {
		return pincode;
	}

	public void setPincode(String pincode) {
		this.pincode = pincode;
	}

	public String getPreferredLanguage() {
		return preferredLanguage;
	}

	public void setPreferredLanguage(String preferredLanguage) {
		this.preferredLanguage = preferredLanguage;
	}

	public String getTenantCode() {
		return tenantCode;
	}

	public void setTenantCode(String tenantCode) {
		this.tenantCode = tenantCode;
	}

	public boolean isAcceptTerms() {
		return acceptTerms;
	}

	public void setAcceptTerms(boolean acceptTerms) {
		this.acceptTerms = acceptTerms;
	}
}
