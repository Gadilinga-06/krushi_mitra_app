package com.krushimitra.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for public self-service FPO / Agri Organization SaaS onboarding.
 */
public class TenantOnboardingRequest {

	@NotBlank(message = "Organization code is required")
	@Pattern(regexp = "^[A-Za-z0-9_]{3,40}$", message = "Organization code must be 3-40 letters, numbers, or underscores")
	private String code;

	@NotBlank(message = "Organization name is required")
	@Size(min = 3, max = 150)
	private String name;

	@NotBlank(message = "Organization type is required")
	@Size(max = 50)
	private String organizationType = "FPO";

	@NotBlank(message = "Contact email is required")
	@Email(message = "Please enter a valid contact email")
	private String contactEmail;

	@Size(max = 20)
	private String contactPhone;

	@NotBlank(message = "State is required")
	@Size(max = 80)
	private String state = "Karnataka";

	@Size(max = 80)
	private String district;

	private String planCode = "FPO_STANDARD";

	private String billingCycle = "MONTHLY";

	@NotBlank(message = "Administrator full name is required")
	@Size(min = 2, max = 150)
	private String adminFullName;

	@NotBlank(message = "Administrator email is required")
	@Email(message = "Please enter a valid administrator email")
	private String adminEmail;

	@NotBlank(message = "Administrator password is required")
	@Size(min = 8, max = 72, message = "Password must be at least 8 characters")
	@Pattern(
			regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&#^()_+=-]).{8,}$",
			message = "Password must include uppercase, lowercase, number, and special character"
	)
	private String adminPassword;

	@NotBlank(message = "Please confirm administrator password")
	private String confirmPassword;

	public String getCode() {
		return code;
	}

	public void setCode(String code) {
		this.code = code;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getOrganizationType() {
		return organizationType;
	}

	public void setOrganizationType(String organizationType) {
		this.organizationType = organizationType;
	}

	public String getContactEmail() {
		return contactEmail;
	}

	public void setContactEmail(String contactEmail) {
		this.contactEmail = contactEmail;
	}

	public String getContactPhone() {
		return contactPhone;
	}

	public void setContactPhone(String contactPhone) {
		this.contactPhone = contactPhone;
	}

	public String getState() {
		return state;
	}

	public void setState(String state) {
		this.state = state;
	}

	public String getDistrict() {
		return district;
	}

	public void setDistrict(String district) {
		this.district = district;
	}

	public String getPlanCode() {
		return planCode;
	}

	public void setPlanCode(String planCode) {
		this.planCode = planCode;
	}

	public String getBillingCycle() {
		return billingCycle;
	}

	public void setBillingCycle(String billingCycle) {
		this.billingCycle = billingCycle;
	}

	public String getAdminFullName() {
		return adminFullName;
	}

	public void setAdminFullName(String adminFullName) {
		this.adminFullName = adminFullName;
	}

	public String getAdminEmail() {
		return adminEmail;
	}

	public void setAdminEmail(String adminEmail) {
		this.adminEmail = adminEmail;
	}

	public String getAdminPassword() {
		return adminPassword;
	}

	public void setAdminPassword(String adminPassword) {
		this.adminPassword = adminPassword;
	}

	public String getConfirmPassword() {
		return confirmPassword;
	}

	public void setConfirmPassword(String confirmPassword) {
		this.confirmPassword = confirmPassword;
	}
}
