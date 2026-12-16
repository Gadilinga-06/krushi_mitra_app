package com.krushimitra.entity;

import com.krushimitra.exception.TenantIsolationException;
import com.krushimitra.multitenancy.TenantContext;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;

/**
 * Base superclass for entities that belong to a specific SaaS tenant.
 * Automatically binds and enforces tenant_id on persistence operations.
 */
@MappedSuperclass
public abstract class TenantAwareEntity extends BaseEntity {

	@Column(name = "tenant_id", nullable = false, updatable = false)
	private Long tenantId;

	@PrePersist
	protected void assignTenantBeforePersist() {
		Long activeTenantId = TenantContext.getTenantId();
		if (this.tenantId == null && activeTenantId != null) {
			this.tenantId = activeTenantId;
		}
		if (this.tenantId == null) {
			throw new TenantIsolationException("Tenant ID must be resolved before persisting tenant-scoped entity.");
		}
		if (activeTenantId != null && !activeTenantId.equals(this.tenantId)) {
			throw new TenantIsolationException("Cross-tenant write attempt blocked.");
		}
	}

	@PreUpdate
	protected void verifyTenantBeforeUpdate() {
		Long activeTenantId = TenantContext.getTenantId();
		if (activeTenantId != null && !activeTenantId.equals(this.tenantId)) {
			throw new TenantIsolationException("Cross-tenant modification attempt blocked.");
		}
	}

	public Long getTenantId() {
		return tenantId;
	}

	public void setTenantId(Long tenantId) {
		this.tenantId = tenantId;
	}
}
