package com.krushimitra.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Platform-admin request DTO for provisioning a new SaaS tenant organization.
 */
public class AdminTenantCreateRequest {

	@NotBlank(message = "Tenant code is required")
	@Pattern(regexp = "^[A-Za-z0-9_]{3,40}$", message = "Tenant code must be 3-40 letters, numbers, or underscores")
	private String code;

	@NotBlank(message = "Organization name is required")
	@Size(min = 3, max = 150)
	private String name;

	@NotBlank(message = "Organization type is required")
	@Size(max = 50)
	private String organizationType = "FPO";

	@Email(message = "Enter a valid contact email")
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

	private boolean startAsTrial = true;

	@Size(max = 150)
	private String adminFullName;

	@Email(message = "Enter a valid tenant admin email")
	private String adminEmail;

	@Size(max = 72)
	private String adminPassword;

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

	public boolean isStartAsTrial() {
		return startAsTrial;
	}

	public void setStartAsTrial(boolean startAsTrial) {
		this.startAsTrial = startAsTrial;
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
}
