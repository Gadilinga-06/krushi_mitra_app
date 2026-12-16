package com.krushimitra.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Security and administrative audit trail record.
 */
@Entity
@Table(name = "audit_logs")
public class AuditLog extends BaseEntity {

	@Column(name = "tenant_id")
	private Long tenantId;

	@Column(name = "actor_user_id")
	private Long actorUserId;

	@Column(name = "actor_role", length = 50)
	private String actorRole;

	@Column(name = "action", nullable = false, length = 100)
	private String action;

	@Column(name = "entity_type", length = 80)
	private String entityType;

	@Column(name = "entity_id", length = 80)
	private String entityId;

	@Column(name = "ip_address", length = 64)
	private String ipAddress;

	@Column(name = "details", columnDefinition = "TEXT")
	private String details;

	public Long getTenantId() {
		return tenantId;
	}

	public void setTenantId(Long tenantId) {
		this.tenantId = tenantId;
	}

	public Long getActorUserId() {
		return actorUserId;
	}

	public void setActorUserId(Long actorUserId) {
		this.actorUserId = actorUserId;
	}

	public String getActorRole() {
		return actorRole;
	}

	public void setActorRole(String actorRole) {
		this.actorRole = actorRole;
	}

	public String getAction() {
		return action;
	}

	public void setAction(String action) {
		this.action = action;
	}

	public String getEntityType() {
		return entityType;
	}

	public void setEntityType(String entityType) {
		this.entityType = entityType;
	}

	public String getEntityId() {
		return entityId;
	}

	public void setEntityId(String entityId) {
		this.entityId = entityId;
	}

	public String getIpAddress() {
		return ipAddress;
	}

	public void setIpAddress(String ipAddress) {
		this.ipAddress = ipAddress;
	}

	public String getDetails() {
		return details;
	}

	public void setDetails(String details) {
		this.details = details;
	}
}
