package com.krushimitra.dto;

import java.time.Instant;

public record AuditLogDto(
		Long id,
		Long actorUserId,
		String actorRole,
		String action,
		String entityType,
		String entityId,
		String details,
		Instant createdAt
) {
}
