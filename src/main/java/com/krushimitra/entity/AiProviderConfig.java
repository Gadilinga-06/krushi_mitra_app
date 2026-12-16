package com.krushimitra.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "ai_provider_configs")
public class AiProviderConfig extends BaseEntity {

	@Column(name = "tenant_id")
	private Long tenantId;

	@Column(name = "provider_code", nullable = false, length = 64)
	private String providerCode = "NONE";

	@Column(name = "identification_enabled", nullable = false)
	private boolean identificationEnabled = false;

	@Column(name = "confidence_threshold", nullable = false, precision = 4, scale = 2)
	private BigDecimal confidenceThreshold = new BigDecimal("0.55");

	@Column(name = "updated_by_user_id")
	private Long updatedByUserId;

	public Long getTenantId() { return tenantId; }
	public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
	public String getProviderCode() { return providerCode; }
	public void setProviderCode(String providerCode) { this.providerCode = providerCode; }
	public boolean isIdentificationEnabled() { return identificationEnabled; }
	public void setIdentificationEnabled(boolean identificationEnabled) { this.identificationEnabled = identificationEnabled; }
	public BigDecimal getConfidenceThreshold() { return confidenceThreshold; }
	public void setConfidenceThreshold(BigDecimal confidenceThreshold) { this.confidenceThreshold = confidenceThreshold; }
	public Long getUpdatedByUserId() { return updatedByUserId; }
	public void setUpdatedByUserId(Long updatedByUserId) { this.updatedByUserId = updatedByUserId; }
}
