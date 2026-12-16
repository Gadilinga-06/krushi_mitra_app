package com.krushimitra.entity;

import com.krushimitra.constants.TenantStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/**
 * Multi-tenant SaaS organization entity.
 */
@Entity
@Table(name = "tenants")
public class Tenant extends BaseEntity {

	@Column(name = "code", nullable = false, unique = true, length = 64)
	private String code;

	@Column(name = "name", nullable = false, length = 150)
	private String name;

	@Column(name = "organization_type", nullable = false, length = 50)
	private String organizationType = "PLATFORM";

	@Column(name = "contact_email", length = 150)
	private String contactEmail;

	@Column(name = "contact_phone", length = 20)
	private String contactPhone;

	@Column(name = "state", length = 80)
	private String state;

	@Column(name = "district", length = 80)
	private String district;

	@Enumerated(EnumType.STRING)
	@Column(name = "status", nullable = false, length = 30)
	private TenantStatus status = TenantStatus.ACTIVE;

	@Column(name = "settings_json", columnDefinition = "json")
	private String settingsJson;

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

	public TenantStatus getStatus() {
		return status;
	}

	public void setStatus(TenantStatus status) {
		this.status = status;
	}

	public String getSettingsJson() {
		return settingsJson;
	}

	public void setSettingsJson(String settingsJson) {
		this.settingsJson = settingsJson;
	}
}
