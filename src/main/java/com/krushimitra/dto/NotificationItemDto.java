package com.krushimitra.dto;

import java.time.Instant;

public record NotificationItemDto(
		Long id,
		String notificationType,
		String category,
		String priority,
		String deliveryChannel,
		String deliveryStatus,
		String title,
		String message,
		boolean read,
		String actionUrl,
		Instant createdAt
) {
}
