package com.krushimitra.service;

public interface AuditLogService {

	void log(Long tenantId, Long actorUserId, String actorRole, String action,
			String entityType, String entityId, String ipAddress, String details);
}
