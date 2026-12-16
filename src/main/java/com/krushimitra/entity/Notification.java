package com.krushimitra.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "notifications")
public class Notification extends TenantAwareEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@Column(name = "notification_type", nullable = false, length = 50)
	private String notificationType;

	@Column(name = "category", nullable = false, length = 50)
	private String category = "GENERAL";

	@Column(name = "priority", nullable = false, length = 20)
	private String priority = "NORMAL";

	@Column(name = "delivery_channel", nullable = false, length = 20)
	private String deliveryChannel = "IN_APP";

	@Column(name = "delivery_status", nullable = false, length = 30)
	private String deliveryStatus = "DELIVERED";

	@Column(name = "title", nullable = false, length = 200)
	private String title;

	@Column(name = "message", nullable = false, columnDefinition = "TEXT")
	private String message;

	@Column(name = "is_read", nullable = false)
	private boolean read = false;

	@Column(name = "action_url", length = 300)
	private String actionUrl;

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}

	public String getNotificationType() {
		return notificationType;
	}

	public void setNotificationType(String notificationType) {
		this.notificationType = notificationType;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = message;
	}

	public boolean isRead() {
		return read;
	}

	public void setRead(boolean read) {
		this.read = read;
	}

	public String getActionUrl() {
		return actionUrl;
	}

	public void setActionUrl(String actionUrl) {
		this.actionUrl = actionUrl;
	}

	public String getCategory() { return category; }
	public void setCategory(String category) { this.category = category; }
	public String getPriority() { return priority; }
	public void setPriority(String priority) { this.priority = priority; }
	public String getDeliveryChannel() { return deliveryChannel; }
	public void setDeliveryChannel(String deliveryChannel) { this.deliveryChannel = deliveryChannel; }
	public String getDeliveryStatus() { return deliveryStatus; }
	public void setDeliveryStatus(String deliveryStatus) { this.deliveryStatus = deliveryStatus; }
}
