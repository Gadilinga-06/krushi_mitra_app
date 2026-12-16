package com.krushimitra.multitenancy;

/**
 * Thread-local holder for the active tenant ID of the current request/task.
 * Always clear at the end of request processing to prevent cross-request leakage.
 */
public final class TenantContext {

	private static final ThreadLocal<Long> CURRENT_TENANT = new ThreadLocal<>();

	private TenantContext() {
	}

	public static void setTenantId(Long tenantId) {
		CURRENT_TENANT.set(tenantId);
	}

	public static Long getTenantId() {
		return CURRENT_TENANT.get();
	}

	public static void clear() {
		CURRENT_TENANT.remove();
	}
}
