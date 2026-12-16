package com.krushimitra.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.krushimitra.entity.AuditLog;
import com.krushimitra.repository.AuditLogRepository;
import com.krushimitra.service.AuditLogService;

@Service
public class AuditLogServiceImpl implements AuditLogService {

	private final AuditLogRepository auditLogRepository;

	public AuditLogServiceImpl(AuditLogRepository auditLogRepository) {
		this.auditLogRepository = auditLogRepository;
	}

	@Override
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void log(Long tenantId, Long actorUserId, String actorRole, String action,
			String entityType, String entityId, String ipAddress, String details) {
		AuditLog entry = new AuditLog();
		entry.setTenantId(tenantId);
		entry.setActorUserId(actorUserId);
		entry.setActorRole(actorRole);
		entry.setAction(action);
		entry.setEntityType(entityType);
		entry.setEntityId(entityId);
		entry.setIpAddress(ipAddress);
		entry.setDetails(details);
		auditLogRepository.save(entry);
	}
}
