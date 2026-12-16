package com.krushimitra.entity;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "agricultural_announcements")
public class AgriculturalAnnouncement extends BaseEntity {

	@Column(name = "tenant_id")
	private Long tenantId;

	@Column(name = "created_by_user_id", nullable = false)
	private Long createdByUserId;

	@Column(name = "title_en", nullable = false, length = 200)
	private String titleEn;

	@Column(name = "title_kn", length = 200)
	private String titleKn;

	@Column(name = "body_en", nullable = false, columnDefinition = "TEXT")
	private String bodyEn;

	@Column(name = "body_kn", columnDefinition = "TEXT")
	private String bodyKn;

	@Column(name = "priority", nullable = false, length = 30)
	private String priority = "NORMAL";

	@Column(name = "active", nullable = false)
	private boolean active = true;

	@Column(name = "published_at", nullable = false)
	private Instant publishedAt = Instant.now();

	@Column(name = "expires_at")
	private LocalDate expiresAt;

	public Long getTenantId() {
		return tenantId;
	}

	public void setTenantId(Long tenantId) {
		this.tenantId = tenantId;
	}

	public Long getCreatedByUserId() {
		return createdByUserId;
	}

	public void setCreatedByUserId(Long createdByUserId) {
		this.createdByUserId = createdByUserId;
	}

	public String getTitleEn() {
		return titleEn;
	}

	public void setTitleEn(String titleEn) {
		this.titleEn = titleEn;
	}

	public String getTitleKn() {
		return titleKn;
	}

	public void setTitleKn(String titleKn) {
		this.titleKn = titleKn;
	}

	public String getBodyEn() {
		return bodyEn;
	}

	public void setBodyEn(String bodyEn) {
		this.bodyEn = bodyEn;
	}

	public String getBodyKn() {
		return bodyKn;
	}

	public void setBodyKn(String bodyKn) {
		this.bodyKn = bodyKn;
	}

	public String getPriority() {
		return priority;
	}

	public void setPriority(String priority) {
		this.priority = priority;
	}

	public boolean isActive() {
		return active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

	public Instant getPublishedAt() {
		return publishedAt;
	}

	public void setPublishedAt(Instant publishedAt) {
		this.publishedAt = publishedAt;
	}

	public LocalDate getExpiresAt() {
		return expiresAt;
	}

	public void setExpiresAt(LocalDate expiresAt) {
		this.expiresAt = expiresAt;
	}
}
