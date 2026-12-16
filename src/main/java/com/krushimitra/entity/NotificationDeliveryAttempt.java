package com.krushimitra.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "notification_delivery_attempts")
public class NotificationDeliveryAttempt extends TenantAwareEntity {

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "notification_id", nullable = false)
	private Notification notification;

	@Column(name = "channel", nullable = false, length = 20)
	private String channel;

	@Column(name = "recipient", length = 180)
	private String recipient;

	@Column(name = "status", nullable = false, length = 30)
	private String status = "PENDING";

	@Column(name = "attempt_count", nullable = false)
	private int attemptCount = 0;

	@Column(name = "max_attempts", nullable = false)
	private int maxAttempts = 3;

	@Column(name = "next_retry_at")
	private Instant nextRetryAt;

	@Column(name = "last_error", length = 500)
	private String lastError;

	public Notification getNotification() { return notification; }
	public void setNotification(Notification notification) { this.notification = notification; }
	public String getChannel() { return channel; }
	public void setChannel(String channel) { this.channel = channel; }
	public String getRecipient() { return recipient; }
	public void setRecipient(String recipient) { this.recipient = recipient; }
	public String getStatus() { return status; }
	public void setStatus(String status) { this.status = status; }
	public int getAttemptCount() { return attemptCount; }
	public void setAttemptCount(int attemptCount) { this.attemptCount = attemptCount; }
	public int getMaxAttempts() { return maxAttempts; }
	public void setMaxAttempts(int maxAttempts) { this.maxAttempts = maxAttempts; }
	public Instant getNextRetryAt() { return nextRetryAt; }
	public void setNextRetryAt(Instant nextRetryAt) { this.nextRetryAt = nextRetryAt; }
	public String getLastError() { return lastError; }
	public void setLastError(String lastError) { this.lastError = lastError; }
}
