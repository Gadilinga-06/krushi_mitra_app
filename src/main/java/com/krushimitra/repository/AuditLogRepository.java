package com.krushimitra.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.krushimitra.entity.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

	List<AuditLog> findTop20ByTenantIdOrderByCreatedAtDesc(Long tenantId);

	Page<AuditLog> findAllByTenantIdOrderByCreatedAtDesc(Long tenantId, Pageable pageable);

	Page<AuditLog> findAllByTenantIdAndActionContainingIgnoreCaseOrderByCreatedAtDesc(
			Long tenantId, String action, Pageable pageable);
}
