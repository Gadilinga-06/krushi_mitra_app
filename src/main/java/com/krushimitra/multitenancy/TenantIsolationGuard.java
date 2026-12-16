package com.krushimitra.multitenancy;

import org.springframework.stereotype.Component;

import com.krushimitra.entity.TenantAwareEntity;
import com.krushimitra.exception.TenantIsolationException;
import com.krushimitra.exception.UnauthorizedAccessException;

/**
 * Central guard for enforcing tenant isolation and resource ownership checks.
 */
@Component
public class TenantIsolationGuard {

	public Long requireCurrentTenantId() {
		Long tenantId = TenantContext.getTenantId();
		if (tenantId == null) {
			throw new TenantIsolationException("Active tenant context is missing.");
		}
		return tenantId;
	}

	public void assertSameTenant(TenantAwareEntity entity) {
		Long activeTenantId = requireCurrentTenantId();
		if (entity == null || !activeTenantId.equals(entity.getTenantId())) {
			throw new TenantIsolationException("Cross-tenant access denied.");
		}
	}

	public void assertSameTenant(Long resourceTenantId) {
		Long activeTenantId = requireCurrentTenantId();
		if (resourceTenantId == null || !activeTenantId.equals(resourceTenantId)) {
			throw new TenantIsolationException("Cross-tenant access denied.");
		}
	}

	public void assertOwnerOrAdmin(Long ownerUserId, Long currentUserId, boolean isAdmin) {
		if (!isAdmin && (ownerUserId == null || !ownerUserId.equals(currentUserId))) {
			throw new UnauthorizedAccessException("You are not authorized to access this resource.");
		}
	}
}
