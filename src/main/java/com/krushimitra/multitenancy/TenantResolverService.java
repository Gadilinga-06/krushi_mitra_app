package com.krushimitra.multitenancy;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.krushimitra.constants.AppConstants;
import com.krushimitra.constants.TenantStatus;
import com.krushimitra.entity.Tenant;
import com.krushimitra.exception.ResourceNotFoundException;
import com.krushimitra.exception.TenantIsolationException;
import com.krushimitra.repository.TenantRepository;

/**
 * Resolves and validates active SaaS tenants by code or ID.
 */
@Service
public class TenantResolverService {

	private final TenantRepository tenantRepository;

	public TenantResolverService(TenantRepository tenantRepository) {
		this.tenantRepository = tenantRepository;
	}

	public Tenant resolveActiveTenantByCodeOrDefault(String tenantCode) {
		String effectiveCode = StringUtils.hasText(tenantCode)
				? tenantCode.trim()
				: AppConstants.DEFAULT_TENANT_CODE;
		Tenant tenant = tenantRepository.findByCodeIgnoreCase(effectiveCode)
				.orElseThrow(() -> new ResourceNotFoundException("Organization tenant not found: " + effectiveCode));
		assertTenantActive(tenant);
		return tenant;
	}

	public Tenant resolveActiveTenantById(Long tenantId) {
		if (tenantId == null) {
			throw new TenantIsolationException("Organization tenant context is required.");
		}
		Tenant tenant = tenantRepository.findById(tenantId)
				.orElseThrow(() -> new ResourceNotFoundException("Organization tenant not found."));
		assertTenantActive(tenant);
		return tenant;
	}

	private void assertTenantActive(Tenant tenant) {
		if (tenant.getStatus() != TenantStatus.ACTIVE) {
			throw new TenantIsolationException("This organization tenant is currently " + tenant.getStatus() + ".");
		}
	}
}
